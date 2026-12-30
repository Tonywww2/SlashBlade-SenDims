package com.tonywww.slashblade_sendims.astralgem;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.tonywww.deeprealm4th.astral.data.GemPayload;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Affix;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Operation;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/** 管理员命令 /astralgem：生成指定的宝石，修改主手宝石的词条与强化。 */
public final class GemCommand {
    private static final List<String> STATS = List.of("size", "purity", "polish");
    private static final List<String> OPERATIONS = List.of("flat", "percent");

    private GemCommand() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("astralgem").requires(source -> source.hasPermission(2))
                .then(Commands.literal("list").executes(GemCommand::list))
                .then(Commands.literal("roll")
                        .then(kind().then(word("tier", AstralGems.TIERS).executes(GemCommand::roll))))
                .then(Commands.literal("create").then(kind().then(word("primary", AstralGems.PRIMARIES)
                        .then(number("size", 500).then(number("purity", 200).then(number("polish", 100)
                                .executes(GemCommand::create)))))))
                .then(edit("affix")).then(edit("reinforce"))
                .then(Commands.literal("cleanse").executes(context -> change(context, gem -> with(gem,
                        gem.affixes().stream().filter(affix -> affix.value() >= 0).toList(), gem.reinforcements())))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> kind() {
        return Commands.argument("kind", IntegerArgumentType.integer(1, 34));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> word(String name, List<String> values) {
        return Commands.argument(name, StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(values, builder));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Double> number(String name, double most) {
        return Commands.argument(name, DoubleArgumentType.doubleArg(1, most));
    }

    /** affix 加自然词条，reinforce 加强化；百分比写小数，0.1 即 10%。 */
    private static LiteralArgumentBuilder<CommandSourceStack> edit(String mode) {
        return Commands.literal(mode).then(word("stat", STATS).then(word("operation", OPERATIONS)
                .then(Commands.argument("value", DoubleArgumentType.doubleArg()).executes(context -> {
                    boolean natural = mode.equals("affix");
                    String operation = pick(context, "operation", OPERATIONS).toUpperCase(Locale.ROOT);
                    Affix added = new Affix(AstralGems.stat(pick(context, "stat", STATS)),
                            Operation.valueOf(operation), DoubleArgumentType.getDouble(context, "value"));
                    return change(context, gem -> {
                        List<Affix> list = new ArrayList<>(natural ? gem.affixes() : gem.reinforcements());
                        list.add(added);
                        return with(gem, natural ? list : gem.affixes(), natural ? gem.reinforcements() : list);
                    });
                }))));
    }

    private static String pick(CommandContext<CommandSourceStack> context, String name, List<String> values)
            throws CommandSyntaxException {
        String value = StringArgumentType.getString(context, name);
        if (!values.contains(value)) throw failure("可用的值：" + String.join("、", values));
        return value;
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        for (List<GemRule> rules : GemRules.BY_ITEM.values()) {
            String letters = rules.stream().map(GemRule::letter).collect(Collectors.joining("、"));
            context.getSource().sendSystemMessage(Component.literal(rules.get(0).number + "．")
                    .append(AstralGems.item(rules.get(0).item).getDescription()).append("：" + letters));
        }
        return GemRules.BY_ITEM.size();
    }

    private static int roll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String tier = pick(context, "tier", AstralGems.TIERS);
        GemRule rule = rule(context, "alpha");
        GemProcessing.Agent agent = GemProcessing.AGENTS.values().stream()
                .filter(each -> each.tier().equals(tier)).findFirst().orElseThrow();
        ServerPlayer player = context.getSource().getPlayerOrException();
        player.getInventory().placeItemBackInInventory(GemProcessing.process(new ItemStack(AstralGems.item(rule.item)),
                agent, player.getLuck(), player.getRandom()));
        return 1;
    }

    private static int create(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GemRule rule = rule(context, pick(context, "primary", AstralGems.PRIMARIES));
        GemPayload.Natural natural = new GemPayload.Natural(DoubleArgumentType.getDouble(context, "size"),
                DoubleArgumentType.getDouble(context, "purity"), DoubleArgumentType.getDouble(context, "polish"));
        CompoundTag extensions = new CompoundTag();
        extensions.putBoolean("processed", true);
        extensions.putInt("enhancement_uses", 0);
        GemPayload gem = new GemPayload(rule.item, rule.primary, natural, List.of(), List.of(), extensions);
        context.getSource().getPlayerOrException().getInventory()
                .placeItemBackInInventory(GemProcessing.write(new ItemStack(AstralGems.item(rule.item)), gem));
        return 1;
    }

    private static int change(CommandContext<CommandSourceStack> context, UnaryOperator<GemPayload> edit)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        GemData gem = GemData.read(stack);
        if (gem == null || stack.getCount() != 1) throw failure("主手需要拿着 1 件加工过的宝石、填充物或徽章。");
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, GemProcessing.write(stack, edit.apply(gem.payload)));
        } catch (IllegalArgumentException error) {
            throw failure(error.getMessage());
        }
        return 1;
    }

    private static GemPayload with(GemPayload gem, List<Affix> affixes, List<Affix> reinforcements) {
        return new GemPayload(gem.sourceItem(), gem.primary(), gem.natural(), affixes, reinforcements,
                gem.extensions());
    }

    private static GemRule rule(CommandContext<CommandSourceStack> context, String primary)
            throws CommandSyntaxException {
        GemRule rule = GemRules.TABLE.get(IntegerArgumentType.getInteger(context, "kind") + ":" + primary);
        if (rule == null) throw failure("这种宝石没有字母 " + primary + "，可用 /astralgem list 查看。");
        return rule;
    }

    private static CommandSyntaxException failure(String message) {
        return new SimpleCommandExceptionType(Component.literal(message)).create();
    }
}
