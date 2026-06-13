package com.zhipin.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 文件内容安全校验：通过 Magic Bytes 验证文件真实类型
 */
public class FileValidator {

    private static final Map<String, byte[][]> MAGIC_BYTES = new HashMap<>();

    static {
        // 图片
        MAGIC_BYTES.put("image", new byte[][]{
            {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF},                // JPEG
            {(byte) 0x89, 0x50, 0x4E, 0x47},                        // PNG
            {0x47, 0x49, 0x46, 0x38},                                // GIF
            {0x42, 0x4D},                                            // BMP
            {0x52, 0x49, 0x46, 0x46},                                // WEBP (RIFF header)
        });

        // 文档
        MAGIC_BYTES.put("document", new byte[][]{
            {0x25, 0x50, 0x44, 0x46},                                // PDF
            {(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0},          // DOC/XLS (OLE2)
            {0x50, 0x4B, 0x03, 0x04},                                // DOCX/XLSX (ZIP-based)
        });
    }

    private static final Set<String> DANGEROUS_EXTENSIONS = Set.of(
        ".exe", ".bat", ".cmd", ".sh", ".ps1", ".vbs", ".js", ".jsp",
        ".php", ".asp", ".aspx", ".py", ".rb", ".pl", ".cgi",
        ".html", ".htm", ".svg", ".xml", ".svgz"
    );

    /**
     * 校验上传文件是否安全
     * @param input 文件输入流（会读取头部字节，不影响后续使用）
     * @param originalFilename 原始文件名
     * @param allowedCategory 允许的文件类别："image" 或 "document"
     * @return null 表示通过，否则返回错误信息
     */
    public static String validate(InputStream input, String originalFilename, String allowedCategory) throws IOException {
        if (originalFilename == null || originalFilename.isBlank()) {
            return "文件名无效";
        }

        // 检查危险扩展名
        String lowerName = originalFilename.toLowerCase();
        for (String ext : DANGEROUS_EXTENSIONS) {
            if (lowerName.endsWith(ext)) {
                return "不支持的文件类型: " + ext;
            }
        }

        // 检查文件名中的路径穿越
        if (originalFilename.contains("..") || originalFilename.contains("/") || originalFilename.contains("\\")) {
            return "文件名包含非法字符";
        }

        // 读取文件头部字节进行 Magic Bytes 校验
        byte[] header = new byte[8];
        int bytesRead = input.read(header);
        input.reset(); // 重置流，确保后续可以正常读取

        if (bytesRead < 2) {
            return "文件内容为空或无法读取";
        }

        byte[][] allowedMagic = MAGIC_BYTES.get(allowedCategory);
        if (allowedMagic == null) {
            return "不支持的文件类别";
        }

        boolean magicMatch = false;
        for (byte[] magic : allowedMagic) {
            if (bytesRead >= magic.length && Arrays.equals(Arrays.copyOf(header, magic.length), magic)) {
                magicMatch = true;
                break;
            }
        }

        if (!magicMatch) {
            return "文件内容与声明的类型不匹配，可能存在安全风险";
        }

        return null;
    }
}
