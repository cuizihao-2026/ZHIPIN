-- ============================================
-- 智聘系统测试数据（密码均为 123456）
-- ============================================
USE zhipin;

-- 重置自增起始值
ALTER TABLE `job_application` AUTO_INCREMENT = 1;
ALTER TABLE `application_record` AUTO_INCREMENT = 1;
ALTER TABLE `resume` AUTO_INCREMENT = 199;
ALTER TABLE `job` AUTO_INCREMENT = 1;
ALTER TABLE `employer` AUTO_INCREMENT = 1;

-- ============================================
-- 求职者 ID 映射（已由用户自行插入）
-- 张三=3, 李四=4, 王五=5, 赵六=6, 孙七=7
-- 周八=8, 吴九=9, 郑十=10, 陈一=11, 刘二=12
-- ============================================

-- ============================================
-- 2. 企业（5家）
-- ============================================
INSERT INTO `employer` (`password`, `phone`, `email`, `company_name`, `credit_code`, `industry`, `scale`, `city`, `address`, `description`, `contact_name`, `contact_position`, `website`, `status`, `deleted`)
VALUES
('$2a$10$Kts8tjiQyGNftCOTRxqrneKLZ9ZSK3jTgL1CKNE3TgQev/IpchwDe', '13900002001', 'hr@techstar.cn', '星辰科技', '91110108MA01XXXXX', '互联网/IT', '500-1000人', '北京', '北京市海淀区中关村大街1号', '星辰科技是一家专注于企业级SaaS服务的互联网公司，成立于2015年，核心产品覆盖CRM、ERP等领域，服务超过5000家企业客户。', '赵经理', 'HR总监', 'https://techstar.cn', 1, 0),
('$2a$10$Kts8tjiQyGNftCOTRxqrneKLZ9ZSK3jTgL1CKNE3TgQev/IpchwDe', '13900002002', 'hr@cloudwave.cn', '云浪科技', '91440300MA01YYYYY', '互联网/IT', '200-500人', '深圳', '深圳市南山区科技南路18号', '云浪科技是一家云计算基础设施服务商，提供云服务器、对象存储、CDN等产品，已获得B轮融资。', '钱主管', '招聘主管', 'https://cloudwave.cn', 1, 0),
('$2a$10$Kts8tjiQyGNftCOTRxqrneKLZ9ZSK3jTgL1CKNE3TgQev/IpchwDe', '13900002003', 'hr@shuyuan.cn', '书远教育', '91330100MA01ZZZZZ', '教育', '150-300人', '杭州', '杭州市西湖区文三路22号', '书远教育是一家在线教育平台，专注K12和职业教育领域，注册用户超200万。', '孙老师', '人事经理', 'https://shuyuan.cn', 1, 0),
('$2a$10$Kts8tjiQyGNftCOTRxqrneKLZ9ZSK3jTgL1CKNE3TgQev/IpchwDe', '13900002004', 'hr@huayang.cn', '华阳科技', '91440000MA01AAAAA', '人工智能', '100-200人', '成都', '成都市高新区天府大道88号', '华阳科技专注于AI算法在工业视觉领域的落地应用，已获A轮融资。', '李总', '技术总监', 'https://huayang.cn', 1, 0),
('$2a$10$Kts8tjiQyGNftCOTRxqrneKLZ9ZSK3jTgL1CKNE3TgQev/IpchwDe', '13900002005', 'hr@yuntong.cn', '云通支付', '91310000MA01BBBBB', '金融科技', '500-2000人', '上海', '上海市浦东新区陆家嘴世纪大道1号', '云通支付是国内领先的第三方支付与金融科技平台，年交易额超千亿。', '王经理', '招聘负责人', 'https://yuntong.cn', 1, 0);

-- 星辰科技=1, 云浪科技=2, 书远教育=3, 华阳科技=4, 云通支付=5

-- ============================================
-- 3. 职位（25个，分布5家公司）
-- ============================================
INSERT INTO `job` (`employer_id`, `title`, `description`, `skills`, `experience`, `education`, `salary_min`, `salary_max`, `location`, `status`, `deleted`, `created_at`)
VALUES
-- 星辰科技（6个）
(1, '高级Java开发工程师', '负责核心业务系统的设计与开发，参与系统架构优化，编写高质量代码并指导初中级开发人员。', '["Java","Spring Boot","MySQL","Redis","微服务"]', '3-5年', '本科', 20, 35, '北京', 1, 0, DATE_SUB(NOW(), INTERVAL 20 DAY)),
(1, '前端开发工程师', '负责公司SaaS产品的前端开发，与后端协作完成产品迭代，持续优化用户体验。', '["Vue","JavaScript","TypeScript","Node.js"]', '1-3年', '本科', 15, 25, '北京', 1, 0, DATE_SUB(NOW(), INTERVAL 15 DAY)),
(1, '产品经理', '负责CRM产品的需求调研、功能设计和版本规划，协调研发团队推进产品迭代。', '["产品设计","Axure","数据分析"]', '3-5年', '本科', 18, 30, '北京', 1, 0, DATE_SUB(NOW(), INTERVAL 18 DAY)),
(1, '测试工程师', '负责产品功能测试、自动化测试用例编写，保障产品质量，跟踪缺陷修复。', '["自动化测试","Selenium","JMeter"]', '1-3年', '大专', 10, 18, '北京', 2, 0, DATE_SUB(NOW(), INTERVAL 25 DAY)),
(1, 'UI/UX设计师', '负责SaaS产品的界面设计和交互优化，制定设计规范，提升产品用户体验。', '["Figma","Sketch","用户研究","设计系统"]', '1-3年', '本科', 12, 20, '北京', 1, 0, DATE_SUB(NOW(), INTERVAL 12 DAY)),
(1, '数据分析师', '负责核心业务数据指标体系建设，输出分析报告，驱动业务决策。', '["SQL","Python","Tableau","数据分析"]', '1-3年', '本科', 14, 22, '北京', 1, 0, DATE_SUB(NOW(), INTERVAL 9 DAY)),
(2, 'Go后端开发工程师', '负责云平台的微服务架构设计与开发，高性能中间件的研发与维护。', '["Go","Docker","Kubernetes","Redis","MySQL"]', '3-5年', '本科', 22, 38, '深圳', 1, 0, DATE_SUB(NOW(), INTERVAL 12 DAY)),
(2, '云计算运维工程师', '负责云平台的日常运维、监控告警、故障排查，保障线上服务高可用。', '["Docker","Kubernetes","Linux","Nginx","Elasticsearch"]', '1-3年', '本科', 15, 25, '深圳', 1, 0, DATE_SUB(NOW(), INTERVAL 10 DAY)),
(2, 'Python后端工程师', '负责API网关和数据处理服务开发，参与AI相关功能的技术预研。', '["Python","MongoDB","Redis","RabbitMQ","Docker"]', '3-5年', '本科', 18, 30, '深圳', 1, 0, DATE_SUB(NOW(), INTERVAL 8 DAY)),
(2, '产品运营', '负责云产品的用户增长和运营策略，分析用户行为数据，提升留存和转化。', '["产品运营","数据分析","用户增长"]', '1-3年', '本科', 12, 20, '深圳', 1, 0, DATE_SUB(NOW(), INTERVAL 6 DAY)),
(2, '销售总监', '负责云计算产品的销售策略制定和大客户拓展，带领团队完成业绩目标。', '["销售管理","大客户销售","云计算"]', '5-10年', '大专', 30, 50, '深圳', 1, 0, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(3, '全栈开发工程师', '负责在线教育平台前后端开发，参与教学工具和直播系统建设。', '["Vue","Node.js","MongoDB","WebSocket"]', '1-3年', '本科', 15, 24, '杭州', 1, 0, DATE_SUB(NOW(), INTERVAL 22 DAY)),
(3, '课程运营', '负责课程内容的策划和运营，对接讲师资源，提升课程质量和用户满意度。', '["内容运营","课程设计","用户运营"]', '1-3年', '本科', 10, 16, '杭州', 1, 0, DATE_SUB(NOW(), INTERVAL 19 DAY)),
(3, 'Android开发工程师', '负责教育App的Android端开发，参与技术架构升级。', '["Android","Kotlin","Flutter","MVVM"]', '3-5年', '本科', 18, 28, '杭州', 1, 0, DATE_SUB(NOW(), INTERVAL 16 DAY)),
(3, '市场专员', '负责品牌推广和渠道合作，策划线上营销活动，提升品牌知名度。', '["市场营销","品牌推广","活动策划"]', '不限', '大专', 8, 14, '杭州', 1, 0, DATE_SUB(NOW(), INTERVAL 14 DAY)),
(3, 'iOS开发工程师', '负责教育App的iOS端开发，持续优化用户体验和性能。', '["iOS","Swift","Flutter","SwiftUI"]', '3-5年', '本科', 18, 28, '杭州', 1, 0, DATE_SUB(NOW(), INTERVAL 11 DAY)),
(4, '算法工程师', '负责计算机视觉算法的研发和落地，包括目标检测、图像分割等方向。', '["Python","TensorFlow","PyTorch","OpenCV"]', '3-5年', '硕士', 25, 45, '成都', 1, 0, DATE_SUB(NOW(), INTERVAL 17 DAY)),
(4, '嵌入式开发工程师', '负责AI边缘计算设备的嵌入式软件开发，对接硬件团队。', '["C++","Linux","嵌入式","RTOS"]', '1-3年', '本科', 14, 24, '成都', 1, 0, DATE_SUB(NOW(), INTERVAL 13 DAY)),
(4, '项目经理', '负责AI项目的全生命周期管理，协调算法、硬件、软件团队推进项目交付。', '["项目管理","PMP","敏捷开发"]', '3-5年', '本科', 16, 26, '成都', 1, 0, DATE_SUB(NOW(), INTERVAL 7 DAY)),
(4, 'C++开发工程师', '负责算法SDK的封装和性能优化，支持多平台部署。', '["C++","Python","OpenCV","性能优化"]', '1-3年', '本科', 16, 28, '成都', 1, 0, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5, 'Java架构师', '负责支付核心系统的架构设计与技术演进，保障系统高可用和高并发。', '["Java","Spring Cloud","分布式","高并发"]', '5-10年', '本科', 35, 60, '上海', 1, 0, DATE_SUB(NOW(), INTERVAL 21 DAY)),
(5, '风控算法工程师', '负责交易风控模型的研发和迭代，识别和防范支付欺诈行为。', '["Python","机器学习","风控模型","Spark"]', '3-5年', '硕士', 28, 45, '上海', 1, 0, DATE_SUB(NOW(), INTERVAL 14 DAY)),
(5, '测试开发工程师', '负责支付系统的自动化测试框架搭建和测试工具开发，保障系统质量。', '["Java","Python","自动化测试","CI/CD"]', '3-5年', '本科', 20, 32, '上海', 1, 0, DATE_SUB(NOW(), INTERVAL 10 DAY)),
(5, '财务产品经理', '负责支付结算和财务对账产品设计，深入理解金融业务流程。', '["产品设计","金融","支付","数据分析"]', '3-5年', '本科', 20, 35, '上海', 1, 0, DATE_SUB(NOW(), INTERVAL 6 DAY)),
(5, '数据库DBA', '负责MySQL/Redis/TiDB集群的运维、监控和性能调优，保障数据安全。', '["MySQL","Redis","TiDB","数据库运维"]', '3-5年', '本科', 20, 35, '上海', 1, 0, DATE_SUB(NOW(), INTERVAL 3 DAY));

INSERT INTO `resume` (`id`, `user_id`, `original_filename`, `file_url`, `file_size`, `content`, `name`, `email`, `phone`, `experience`, `summary`, `skills`, `status`, `created_at`)
VALUES
(199, 3, '张三-Java开发简历.pdf', '/uploads/resume/demo1.pdf', 256000, '姓名：张三\n电话：13800001001\n邮箱：zhangsan@example.com\n\n教育背景\n2017-2021 北京大学 计算机科学与技术 本科\n\n工作经历\n2021-2024 极客科技 Java开发工程师\n- 负责电商订单系统的开发与维护\n- 使用Spring Boot搭建微服务，日均处理订单10万+\n- 优化MySQL慢查询，接口响应时间降低40%\n- 引入Redis缓存，数据库QPS降低60%\n\n2024-至今 云帆网络 高级Java开发工程师\n- 主导了用户中心的微服务拆分\n- 用RabbitMQ实现异步消息处理\n- 参与系统架构评审和技术方案设计\n\n技能\nJava, Spring Boot, Spring Cloud, MySQL, Redis, RabbitMQ, Docker, Git, Linux\n\n项目经验\n分布式交易系统：基于Spring Cloud的微服务架构，支持高并发交易处理', '张三', 'zhangsan@example.com', '13800001001', '3年', '3年Java开发经验，参与过大型分布式项目，熟悉微服务架构', '["Java","Spring Boot","MySQL","Redis","RabbitMQ","Docker","Git","Linux"]', '已解析', DATE_SUB(NOW(), INTERVAL 18 DAY)),
(200, 4, '李四-前端简历.pdf', '/uploads/resume/demo2.pdf', 189000, '姓名：李四\n电话：13800001002\n邮箱：lisi@example.com\n\n教育背景\n2016-2020 复旦大学 软件工程 本科\n\n工作经历\n2020-2022 光速科技 前端开发\n- 参与内部管理系统前端开发\n- 使用Vue2 + Element UI构建后台管理界面\n\n2022-至今 网易 高级前端工程师\n- 负责网易云音乐H5页面开发\n- 主导前端工程化建设，引入Vue3 + TypeScript\n- 搭建组件库，提升团队开发效率30%\n\n技能\nVue, React, TypeScript, JavaScript, Node.js, Webpack, Vite, Git', '李四', 'lisi@example.com', '13800001002', '5年', '5年前端开发经验，大型项目架构能力，组件库建设经验', '["Vue","React","TypeScript","JavaScript","Node.js","Webpack","Vite","Git"]', '已解析', DATE_SUB(NOW(), INTERVAL 15 DAY)),
(201, 5, '王五-全栈简历.pdf', '/uploads/resume/demo3.pdf', 215000, '姓名：王五\n电话：13800001003\n邮箱：wangwu@example.com\n\n教育背景\n2018-2022 浙江大学 计算机科学 本科\n\n工作经历\n2022-至今 蓝云科技 全栈工程师\n- 使用Go开发微服务网关，日均处理请求100万+\n- 用Python开发数据采集和清洗管道\n- 负责云原生基础设施维护（Docker/K8s）\n- 使用React开发内部运维平台\n\n技能\nGo, Python, Docker, Kubernetes, React, PostgreSQL, Redis, Linux', '王五', 'wangwu@example.com', '13800001003', '3年', '全栈开发能力，云原生技术栈，有独立项目交付经验', '["Go","Python","Docker","Kubernetes","React","PostgreSQL","Redis","Linux"]', '已解析', DATE_SUB(NOW(), INTERVAL 12 DAY)),
(202, 6, '赵六-后端架构师简历.pdf', '/uploads/resume/demo4.pdf', 320000, '姓名：赵六\n电话：13800001004\n邮箱：zhaoliu@example.com\n\n教育背景\n2012-2016 华中科技大学 计算机 本科\n\n工作经历\n2016-2018 华为 软件开发工程师\n2018-2021 字节跳动 高级后端工程师\n2021-至今 蚂蚁集团 技术专家\n- 主导过多次双11大促保障\n- 设计高并发秒杀系统，QPS峰值10万+\n- 熟悉分布式事务、一致性协议等\n\n技能\nJava, C++, Go, 分布式系统, 微服务, MySQL, Redis, Kafka, Docker', '赵六', 'zhaoliu@example.com', '13800001004', '8年', '8年后端开发，架构设计经验丰富，高并发系统专家', '["Java","Go","分布式系统","微服务","MySQL","Redis","Kafka","Docker"]', '已解析', DATE_SUB(NOW(), INTERVAL 10 DAY)),
(203, 7, '孙七-产品经理简历.pdf', '/uploads/resume/demo5.pdf', 178000, '姓名：孙七\n电话：13800001005\n邮箱：sunqi@example.com\n\n教育背景\n2017-2021 武汉大学 信息管理 本科\n\n工作经历\n2021-2023 极客科技 产品助理\n- 参与CRM产品需求分析和原型设计\n- 输出PRD文档，跟进开发排期\n\n2023-至今 明道云 产品经理\n- 负责企业协作平台的产品规划\n- 用户调研和竞品分析\n- 推动多项功能上线，用户满意度提升25%\n\n技能\n产品设计, Axure, Figma, 数据分析, 用户研究, XMind, 项目管理', '孙七', 'sunqi@example.com', '13800001005', '4年', '4年产品经验，从0到1产品落地能力，B端产品经验丰富', '["产品设计","Axure","Figma","数据分析","用户研究","XMind","项目管理"]', '已解析', DATE_SUB(NOW(), INTERVAL 8 DAY));

-- ============================================
-- 5. 投递记录（25条，覆盖多种状态）
-- ============================================
INSERT INTO `job_application` (`jobseeker_id`, `job_id`, `employer_id`, `resume_id`, `status`, `employer_note`, `interview_time`, `deleted`, `created_at`)
VALUES
-- 张三投递了3个
(3, 1, 1, 199, 3, '技术不错，已安排面试', DATE_ADD(NOW(), INTERVAL 3 DAY), 0, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(3, 7, 2, 199, 2, '简历已查看，待筛选', NULL, 0, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(3, 21, 5, 199, 1, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(4, 2, 1, 200, 1, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(4, 3, 1, 200, 4, '经验不匹配', NULL, 0, DATE_SUB(NOW(), INTERVAL 6 DAY)),
(4, 5, 1, 200, 1, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(4, 22, 5, 200, 3, '初面通过，安排二面', DATE_ADD(NOW(), INTERVAL 5 DAY), 0, DATE_SUB(NOW(), INTERVAL 10 DAY)),
(5, 7, 2, 201, 1, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 7 DAY)),
(5, 9, 2, 201, 3, '技术面通过，等待HR面', DATE_ADD(NOW(), INTERVAL 1 DAY), 0, DATE_SUB(NOW(), INTERVAL 11 DAY)),
(5, 12, 3, 201, 2, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5, 17, 4, 201, 6, '候选人放弃', NULL, 0, DATE_SUB(NOW(), INTERVAL 8 DAY)),
(5, 23, 5, 201, 1, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(6, 1, 1, 202, 5, '已发offer，下周入职', NULL, 0, DATE_SUB(NOW(), INTERVAL 12 DAY)),
(6, 21, 5, 202, 3, '架构师岗位匹配度高', DATE_ADD(NOW(), INTERVAL 2 DAY), 0, DATE_SUB(NOW(), INTERVAL 9 DAY)),
(6, 25, 5, 202, 1, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(7, 3, 1, 203, 2, '产品经验不错', NULL, 0, DATE_SUB(NOW(), INTERVAL 6 DAY)),
(7, 10, 2, 203, 1, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(7, 24, 5, 203, 4, '金融行业经验不足', NULL, 0, DATE_SUB(NOW(), INTERVAL 8 DAY)),
(8, 4, 1, NULL, 1, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(9, 15, 3, NULL, 1, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(10, 8, 2, NULL, 1, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(10, 11, 2, NULL, 3, '运维经验丰富', DATE_ADD(NOW(), INTERVAL 7 DAY), 0, DATE_SUB(NOW(), INTERVAL 9 DAY)),
(11, 6, 1, NULL, 1, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(12, 14, 3, NULL, 2, NULL, NULL, 0, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(12, 16, 3, NULL, 4, 'Swift经验不足', NULL, 0, DATE_SUB(NOW(), INTERVAL 7 DAY));

-- ============================================
-- 6. 申请记录（50条，过去30天逐周递增）
-- ============================================
INSERT INTO `application_record` (`jobseeker_id`, `job_id`, `employer_id`, `created_at`)
VALUES
-- 第1周（2-3条/天）
(3, 1, 1, DATE_SUB(NOW(), INTERVAL 29 DAY)),
(4, 2, 1, DATE_SUB(NOW(), INTERVAL 29 DAY)),
(5, 7, 2, DATE_SUB(NOW(), INTERVAL 28 DAY)),
(3, 7, 2, DATE_SUB(NOW(), INTERVAL 28 DAY)),
(7, 3, 1, DATE_SUB(NOW(), INTERVAL 27 DAY)),
(6, 1, 1, DATE_SUB(NOW(), INTERVAL 27 DAY)),
(8, 4, 1, DATE_SUB(NOW(), INTERVAL 26 DAY)),
(5, 12, 3, DATE_SUB(NOW(), INTERVAL 26 DAY)),
(9, 15, 3, DATE_SUB(NOW(), INTERVAL 25 DAY)),
(10, 8, 2, DATE_SUB(NOW(), INTERVAL 25 DAY)),
(4, 5, 1, DATE_SUB(NOW(), INTERVAL 24 DAY)),
(12, 14, 3, DATE_SUB(NOW(), INTERVAL 24 DAY)),
(3, 21, 5, DATE_SUB(NOW(), INTERVAL 22 DAY)),
(6, 21, 5, DATE_SUB(NOW(), INTERVAL 22 DAY)),
(7, 10, 2, DATE_SUB(NOW(), INTERVAL 22 DAY)),
(11, 6, 1, DATE_SUB(NOW(), INTERVAL 21 DAY)),
(5, 9, 2, DATE_SUB(NOW(), INTERVAL 21 DAY)),
(8, 4, 1, DATE_SUB(NOW(), INTERVAL 20 DAY)),
(4, 22, 5, DATE_SUB(NOW(), INTERVAL 20 DAY)),
(10, 11, 2, DATE_SUB(NOW(), INTERVAL 19 DAY)),
(9, 15, 3, DATE_SUB(NOW(), INTERVAL 19 DAY)),
(12, 16, 3, DATE_SUB(NOW(), INTERVAL 18 DAY)),
(3, 7, 2, DATE_SUB(NOW(), INTERVAL 18 DAY)),
(6, 25, 5, DATE_SUB(NOW(), INTERVAL 17 DAY)),
(5, 17, 4, DATE_SUB(NOW(), INTERVAL 15 DAY)),
(7, 24, 5, DATE_SUB(NOW(), INTERVAL 15 DAY)),
(4, 3, 1, DATE_SUB(NOW(), INTERVAL 14 DAY)),
(8, 4, 1, DATE_SUB(NOW(), INTERVAL 14 DAY)),
(10, 8, 2, DATE_SUB(NOW(), INTERVAL 13 DAY)),
(11, 6, 1, DATE_SUB(NOW(), INTERVAL 13 DAY)),
(12, 14, 3, DATE_SUB(NOW(), INTERVAL 12 DAY)),
(3, 21, 5, DATE_SUB(NOW(), INTERVAL 10 DAY)),
(5, 23, 5, DATE_SUB(NOW(), INTERVAL 9 DAY)),
(6, 21, 5, DATE_SUB(NOW(), INTERVAL 9 DAY)),
(4, 2, 1, DATE_SUB(NOW(), INTERVAL 8 DAY)),
(7, 3, 1, DATE_SUB(NOW(), INTERVAL 8 DAY)),
(9, 15, 3, DATE_SUB(NOW(), INTERVAL 7 DAY)),
(10, 11, 2, DATE_SUB(NOW(), INTERVAL 7 DAY)),
(8, 4, 1, DATE_SUB(NOW(), INTERVAL 6 DAY)),
(12, 14, 3, DATE_SUB(NOW(), INTERVAL 6 DAY)),
(11, 6, 1, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(3, 7, 2, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(4, 22, 5, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(5, 7, 2, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(6, 1, 1, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(7, 10, 2, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(10, 8, 2, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(12, 16, 3, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(4, 3, 1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(8, 4, 1, DATE_SUB(NOW(), INTERVAL 1 DAY));
