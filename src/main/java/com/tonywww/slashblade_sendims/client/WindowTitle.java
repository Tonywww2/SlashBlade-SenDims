package com.tonywww.slashblade_sendims.client;

import com.mojang.logging.LogUtils;
import com.sun.jna.Library;
import com.sun.jna.Native;
import net.minecraft.SharedConstants;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * 游戏窗口标题：系统语言是中文时为「Minecraft 千界万锻 pr261210」，其他为「Minecraft SDBF pr261210」。
 * 系统语言在 Windows 上直接读界面语言：Prism 启动时带 -Duser.language=en，Java 的默认语言不可靠。
 * 版本号取 config/sdbf_version.txt 的第一行非空内容，只读一次；文件不存在或为空时只显示名称。
 * 原标题里版本号之后的部分（「 - 单人游戏」等）保留。
 */
public final class WindowTitle {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static String packVersion;
    private static Boolean chinese;

    private WindowTitle() {
    }

    public static String apply(String original) {
        StringBuilder title = new StringBuilder("Minecraft ").append(isChineseSystem() ? "千界万锻" : "SDBF");
        String version = packVersion();
        if (!version.isEmpty()) title.append(' ').append(version);
        String mcVersion = " " + SharedConstants.getCurrentVersion().getName();
        int at = original.indexOf(mcVersion);
        if (at >= 0) title.append(original, at + mcVersion.length(), original.length());
        return title.toString();
    }

    private static boolean isChineseSystem() {
        if (chinese == null) chinese = detectChinese();
        return chinese;
    }

    /** Windows 读当前用户的界面语言（LANGID 主语言 0x04 为中文）；其他系统或读取失败时看 Java 的显示语言。 */
    private static boolean detectChinese() {
        if (System.getProperty("os.name", "").startsWith("Windows")) {
            try {
                int langId = Kernel32Language.INSTANCE.GetUserDefaultUILanguage() & 0xFFFF;
                return (langId & 0x3FF) == 0x04;
            } catch (Throwable e) {
                LOGGER.warn("[SDBF] Could not read the Windows display language", e);
            }
        }
        return "zh".equals(Locale.getDefault(Locale.Category.DISPLAY).getLanguage());
    }

    private interface Kernel32Language extends Library {
        Kernel32Language INSTANCE = Native.load("kernel32", Kernel32Language.class);

        short GetUserDefaultUILanguage();
    }

    private static String packVersion() {
        if (packVersion == null) {
            String version = "";
            Path file = FMLPaths.CONFIGDIR.get().resolve("sdbf_version.txt");
            if (Files.isRegularFile(file)) {
                try {
                    version = Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                            .map(line -> line.replace("\uFEFF", "").trim())
                            .filter(line -> !line.isEmpty())
                            .findFirst().orElse("");
                } catch (IOException e) {
                    LOGGER.warn("[SDBF] Could not read {}", file, e);
                }
            }
            packVersion = version;
        }
        return packVersion;
    }
}
