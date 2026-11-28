package cn.xiaofuge.ai.domain.agent.service.tool.impl;

import cn.xiaofuge.ai.domain.agent.service.tool.AbstractAgentTool;
import cn.xiaofuge.ai.domain.agent.service.tool.ToolSupport;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * fs_edit 工具：精确替换（old_string 必须唯一匹配，防歧义修改）
 */
@Component("fs_edit")
public class FsEditAgentTool extends AbstractAgentTool {

    @Override
    public String name() {
        return "fs_edit";
    }

    @Override
    public String description() {
        return "精确文本替换编辑。old_string 必须在文件中唯一匹配（除非 replace_all=true），"
                + "匹配 0 次或多次都会拒绝执行——防止歧义修改。修改已有文件优先用本工具。";
    }

    @Override
    public String inputSchema() {
        return "{\"type\":\"object\",\"properties\":{\"path\":{\"type\":\"string\",\"description\":\"目标文件路径\"},\"old_string\":{\"type\":\"string\",\"description\":\"要替换的原文（须唯一）\"},\"new_string\":{\"type\":\"string\",\"description\":\"替换后的新文本\"},\"replace_all\":{\"type\":\"boolean\",\"description\":\"全部替换，默认 false\"}},\"required\":[\"path\",\"old_string\",\"new_string\"]}";
    }

    @Override
    public String execute(String arguments) {
        Map<String, Object> args = ToolSupport.parse(arguments);
        Path file = ToolSupport.resolve(ToolSupport.text(args, "path"));
        if (!Files.isRegularFile(file)) {
            return "错误: 文件不存在 " + file;
        }
        String oldStr = ToolSupport.text(args, "old_string");
        String newStr = ToolSupport.text(args, "new_string");
        boolean replaceAll = Boolean.parseBoolean(ToolSupport.text(args, "replace_all"));
        try {
            String content = Files.readString(file, StandardCharsets.UTF_8);
            int count = content.split(Pattern.quote(oldStr), -1).length - 1;
            if (count == 0) {
                return "错误: old_string 未找到（0 次匹配），未做任何修改。";
            }
            if (count > 1 && !replaceAll) {
                return "错误: old_string 匹配 " + count + " 次，存在歧义。"
                        + "请提供更多上下文使其唯一，或传 replace_all=true。";
            }
            String updated = replaceAll
                    ? content.replace(oldStr, newStr)
                    : content.replaceFirst(Pattern.quote(oldStr),
                            java.util.regex.Matcher.quoteReplacement(newStr));
            Files.writeString(file, updated, StandardCharsets.UTF_8);
            return "已替换 " + (replaceAll ? count : 1) + " 处（" + file + "）";
        } catch (Exception e) {
            return "编辑失败: " + e.getMessage();
        }
    }

}
