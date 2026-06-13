package com.zhipin.controller;

import com.zhipin.common.Result;
import com.zhipin.config.UploadProperties;
import com.zhipin.entity.Resume;
import com.zhipin.mapper.ResumeMapper;
import com.zhipin.util.FileValidator;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.Parser;
import org.apache.tika.sax.ToTextContentHandler;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.SAXException;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/resume")
public class ResumeController {

    private final UploadProperties uploadProperties;
    private final ResumeMapper resumeMapper;

    private static final String[] SKILL_KEYWORDS = {
        "Java", "Python", "Go", "Golang", "JavaScript", "TypeScript", "Node.js",
        "Vue", "React", "Angular", "Next.js", "Nuxt", "jQuery",
        "Spring Boot", "Spring Cloud", "Spring", "MyBatis", "Hibernate", "JPA",
        "MySQL", "PostgreSQL", "Oracle", "MongoDB", "Redis", "Elasticsearch",
        "RabbitMQ", "Kafka", "RocketMQ", "Nginx",
        "Docker", "Kubernetes", "K8s", "Jenkins", "GitLab CI", "GitHub Actions",
        "Linux", "Git", "Maven", "Gradle", "NPM",
        "HTML", "CSS", "Sass", "Less", "Tailwind", "Element Plus",
        "微信小程序", "UniApp", "Taro", "Flutter", "React Native",
        "微服务", "分布式", "高并发", "高可用", "负载均衡",
        "TCP/IP", "HTTP", "WebSocket", "RESTful", "GraphQL",
        "AWS", "阿里云", "腾讯云", "OSS", "CDN",
        "C++", "C#", ".NET", "PHP", "Ruby", "Rust", "Scala", "Kotlin",
        "TensorFlow", "PyTorch", "机器学习", "深度学习", "NLP",
        "Vim", "VS Code", "IntelliJ IDEA", "Eclipse",
    };

    public ResumeController(UploadProperties uploadProperties, ResumeMapper resumeMapper) {
        this.uploadProperties = uploadProperties;
        this.resumeMapper = resumeMapper;
    }

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                              @RequestParam("userId") Long userId) {
        if (file == null || file.isEmpty()) {
            return Result.error("请选择文件");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            return Result.error("文件名无效");
        }

        String extension = getFileExtension(originalFilename);
        if (extension == null) {
            return Result.error("仅支持 PDF、DOC、DOCX 格式");
        }

        // Magic Bytes 校验
        try (InputStream is = file.getInputStream()) {
            String validationError = FileValidator.validate(is, originalFilename, "document");
            if (validationError != null) {
                return Result.error(validationError);
            }
        } catch (IOException e) {
            return Result.error("文件校验失败");
        }

        long maxSize = 10L * 1024 * 1024;
        if (file.getSize() > maxSize) {
            return Result.error("文件大小不能超过 10MB");
        }

        String absoluteUploadBasePath = resolveAbsoluteBasePath();
        String storageFolder = absoluteUploadBasePath + File.separator + "resume";

        try {
            Path basePath = Paths.get(storageFolder);
            if (!Files.exists(basePath)) {
                Files.createDirectories(basePath);
            }

            // 如果用户已有简历，先删除旧文件
            List<Resume> oldList = resumeMapper.findByUserId(userId);
            if (!oldList.isEmpty()) {
                Resume old = oldList.get(0);
                String oldFilename = old.getFileUrl().substring(old.getFileUrl().lastIndexOf("/") + 1);
                File oldFile = new File(storageFolder + File.separator + oldFilename);
                if (oldFile.exists()) {
                    oldFile.delete();
                }
                resumeMapper.deleteByUserId(userId);
            }

            String newFilename = UUID.randomUUID().toString().replace("-", "") + extension;
            String storageFilePath = storageFolder + File.separator + newFilename;
            File destFile = new File(storageFilePath);
            file.transferTo(destFile);

            String accessUrl = uploadProperties.getUrlPrefix() + "/resume/" + newFilename;

            // 解析文件文本内容
            String content = null;
            try (InputStream is = new BufferedInputStream(new FileInputStream(destFile))) {
                Parser parser = new AutoDetectParser();
                ToTextContentHandler handler = new ToTextContentHandler();
                parser.parse(is, handler, new Metadata(), new ParseContext());
                content = cleanParsedText(handler.toString());
            } catch (TikaException | SAXException e) {
                System.out.println("[简历解析] 文件解析失败: " + e.getMessage());
            }

            // 从内容中提取个人信息和技能
            String name = null, email = null, phone = null, experience = null, summary = null, skillsJson = null;
            if (content != null) {
                String lower = content.toLowerCase();

                // 姓名：取第一行非空非噪声文本
                String[] noiseWords = {"docs", "created", "modified", "author", "subject", "title",
                        "microsoft", "word", "adobe", "pdf", "generated", "created by",
                        "页面", "第", "page", "\\d+"};
                for (String line : content.split("\n")) {
                    String t = line.trim();
                    if (t.isEmpty() || t.matches("^[\\s\\p{P}\\p{S}]+$")) continue;
                    boolean isNoise = false;
                    String lowerT = t.toLowerCase();
                    for (String n : noiseWords) {
                        if (lowerT.equals(n) || lowerT.startsWith(n + " ") || lowerT.startsWith(n + ":")) {
                            isNoise = true;
                            break;
                        }
                    }
                    if (isNoise) continue;
                    name = t.replaceAll("^(姓名[：:]?|name[：:]?)", "").trim();
                    break;
                }

                // 邮箱
                java.util.regex.Matcher emailMatcher = java.util.regex.Pattern.compile("\\b[\\w.-]+@[\\w.-]+\\.\\w{2,}\\b").matcher(content);
                if (emailMatcher.find()) email = emailMatcher.group();

                // 手机号
                java.util.regex.Matcher phoneMatcher = java.util.regex.Pattern.compile("1[3-9]\\d{9}").matcher(content);
                if (phoneMatcher.find()) phone = phoneMatcher.group();

                // 工作年限
                java.util.regex.Matcher expMatcher = java.util.regex.Pattern.compile("(\\d+\\s*[年y])").matcher(lower);
                if (expMatcher.find()) experience = expMatcher.group();

                // 个人简介：取「个人简介」「自我评价」等标题后的段落
                java.util.regex.Matcher summaryMatcher = java.util.regex.Pattern.compile(
                        "(?:个人简介|自我评价|关于我|个人描述|自我介绍)[：:\\s]*(.+?)(?:\\n\\n|$)", 
                        java.util.regex.Pattern.DOTALL | java.util.regex.Pattern.CASE_INSENSITIVE
                ).matcher(content);
                if (summaryMatcher.find()) {
                    summary = summaryMatcher.group(1).trim();
                    if (summary.length() > 500) summary = summary.substring(0, 500);
                }

                // 技能标签
                java.util.List<String> found = new java.util.ArrayList<>();
                for (String keyword : SKILL_KEYWORDS) {
                    if (lower.contains(keyword.toLowerCase())) {
                        found.add(keyword);
                    }
                }
                if (!found.isEmpty()) {
                    skillsJson = "[\"" + String.join("\",\"", found) + "\"]";
                }
            }

            // 保存简历记录到数据库
            Resume resume = new Resume();
            resume.setUserId(userId);
            resume.setOriginalFilename(originalFilename);
            resume.setFileUrl(accessUrl);
            resume.setFileSize(file.getSize());
            resume.setContent(content);
            resume.setName(name);
            resume.setEmail(email);
            resume.setPhone(phone);
            resume.setExperience(experience);
            resume.setSummary(summary);
            resume.setSkills(skillsJson);
            resume.setStatus(content != null ? "已解析" : "解析失败");
            resumeMapper.insert(resume);

            Map<String, Object> data = new HashMap<>();
            data.put("id", resume.getId());
            data.put("url", accessUrl);
            data.put("filename", newFilename);
            data.put("originalFilename", originalFilename);
            data.put("fileSize", file.getSize());
            data.put("createdAt", resume.getCreatedAt());

            return Result.success(data);
        } catch (IOException e) {
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<List<Resume>> list(@RequestParam("userId") Long userId) {
        List<Resume> list = resumeMapper.findByUserId(userId);
        return Result.success(list);
    }

    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestBody Resume resume) {
        if (resume.getId() == null) {
            return Result.error("简历ID不能为空");
        }
        resumeMapper.updateProfile(resume);
        return Result.success();
    }

    @PutMapping("/content")
    public Result<Void> updateContent(@RequestBody Map<String, Object> params) {
        Long id = params.get("id") != null ? Long.valueOf(params.get("id").toString()) : null;
        String content = (String) params.get("content");
        if (id == null) {
            return Result.error("简历ID不能为空");
        }
        resumeMapper.updateContent(id, content);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        Resume resume = resumeMapper.findById(id);
        if (resume == null) {
            return Result.error("简历不存在");
        }

        // 所有权校验
        Long currentUserId = com.zhipin.util.SecurityUtil.getCurrentUserId();
        if (currentUserId == null || !currentUserId.equals(resume.getUserId())) {
            return Result.error("无权操作此简历");
        }

        // 删除磁盘文件（从 URL 中提取存储文件名）
        String absoluteUploadBasePath = resolveAbsoluteBasePath();
        String storedFilename = resume.getFileUrl().substring(resume.getFileUrl().lastIndexOf("/") + 1);
        String filePath = absoluteUploadBasePath + File.separator + "resume" + File.separator + storedFilename;
        File file = new File(filePath);
        if (file.exists()) {
            file.delete();
        }

        resumeMapper.deleteById(id);
        return Result.success();
    }

    private String resolveAbsoluteBasePath() {
        String configuredPath = uploadProperties.getPath();
        Path configured = Paths.get(configuredPath);
        if (configured.isAbsolute()) {
            return configuredPath;
        }
        String appHome = System.getProperty("user.dir");
        return Paths.get(appHome, configuredPath).toAbsolutePath().toString();
    }

    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf(".");
        if (lastDotIndex > 0) {
            String ext = filename.substring(lastDotIndex).toLowerCase();
            if (ext.equals(".pdf") || ext.equals(".doc") || ext.equals(".docx")) {
                return ext;
            }
        }
        return null;
    }

    /**
     * 清理解析后的简历文本：
     * 1. 去除 Tika 引入的冗余元信息行
     * 2. 去除页眉页脚/页码行
     * 3. 去除纯分隔符行（---、===、*** 等）
     * 4. 去除行首尾空白，合并连续空行
     * 5. 全角符号→半角，统一空格
     * 6. 如果结果为空返回 null
     */
    private String cleanParsedText(String text) {
        if (text == null || text.isBlank()) return null;

        // ========== PDF/DOC/Tika 元信息噪声关键词 ==========
        String[] noiseLinePatterns = {
            "^\\s*-?\\s*\\d+\\s*-?\\s*$",                // - 1 -  /  1  /  12
            "^page\\s+\\d+\\s+(of|/)\\s+\\d+$",           // Page 1 of 5
            "^\\d+\\s+/\\s+\\d+$",                         // 1 / 5
            "^https?://\\S+$",                              // http://...
            "^\\S+@\\S+\\.\\S{2,}$",                       // 独立的 email（非行内）
            "^(?:created|modified|author|subject|title|keywords|producer|creator|generator|generated|trapped|last.?saved|revision.?number|content.?type|application|company|manager|category|version)[\\s]*:.*$",
            "^x.?tika.*$",
            "^(?:microsoft\\s+(?:word|office|excel|powerpoint)|adobe\\s+(?:acrobat|pdf)|wps\\s+文字|libreoffice|openoffice).*$",
            "^\\S*?\\d{10,}\\S*?$",                        // 连续数字串（≥10位）
            "^(?:第\\s*\\d+\\s*页|页\\s*码|页码).*$",
            "^(?:\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}).*$",    // 单独日期行
            "^[-–—]{3,}$",                                 // 连续短横线
            "^[_=]{3,}$",                                  // 连续下划线或等号
        };

        // 分隔符行：只包含标点和空格（2个字符以上）
        String separatorPattern = "^[\\s\\p{P}\\p{S}]{2,}$";

        // ========== 段落级噪声检测 ==========
        // 只包含数字、日期、URL、邮箱的行，或少于3个字符的行
        String junkLinePattern = "^[\\d\\s\\-–—./:年月日时分秒]{1,10}$";

        String[] lines = text.split("\n");
        StringBuilder sb = new StringBuilder();
        int blankCount = 0;
        boolean foundMeaningfulContent = false;

        for (String line : lines) {
            // 统一全角→半角
            String normalized = normalizeFullWidth(line);
            String trimmed = normalized.trim();

            // 跳过空行（合并连续空行）
            if (trimmed.isEmpty()) {
                blankCount++;
                if (blankCount == 1) sb.append('\n');
                continue;
            }
            blankCount = 0;

            // 跳过纯分隔符行
            if (trimmed.matches(separatorPattern)) continue;

            // 跳过噪声行
            boolean isNoise = false;
            String trimmedLower = trimmed.toLowerCase();
            for (String pattern : noiseLinePatterns) {
                if (trimmedLower.matches(pattern)) {
                    isNoise = true;
                    break;
                }
            }
            if (isNoise) continue;

            // 跳过无意义短行（<=2字符且不是中文）
            if (trimmed.length() <= 2 && !trimmed.matches("[\\u4e00-\\u9fff]{1,2}")) continue;

            // 跳过垃圾行（纯数字/日期/符号）
            if (trimmed.matches(junkLinePattern)) continue;

            // 压缩行内多个连续空格为一个
            String cleaned = trimmed.replaceAll("\\s{2,}", " ");

            // 如果这行是中文内容或包含有意义文本，标记为已找到有意义内容
            if (cleaned.length() >= 4 || cleaned.matches(".*[\\u4e00-\\u9fff].*")) {
                foundMeaningfulContent = true;
            }

            sb.append(cleaned).append('\n');
        }

        String result = sb.toString().trim();

        // 如果没有找到有意义的内容，返回 null
        if (!foundMeaningfulContent || result.isBlank()) return null;

        // 删除开头可能残留的元信息空行
        result = result.replaceAll("(?m)^[\\s\\p{P}\\p{S}]{1,50}$\\n?", "").trim();

        // 压缩3个以上连续换行为2个
        result = result.replaceAll("\\n{3,}", "\n\n");

        return result;
    }

    /**
     * 全角字符→半角（英文字母、数字、符号、空格）
     */
    private String normalizeFullWidth(String s) {
        char[] chars = s.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            char c = chars[i];
            // 全角空格
            if (c == '\u3000' || c == '　') {
                chars[i] = ' ';
                continue;
            }
            // 全角字母数字符号区域：FF01-FF5E → 21-7E
            if (c >= '！' && c <= '～') {
                chars[i] = (char) (c - 0xFEE0);
            }
        }
        return new String(chars);
    }
}
