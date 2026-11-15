USE lost_and_found;

INSERT INTO sys_user (id,openid,nickname,role) VALUES
(1,'demo_001','张同学',0),(2,'demo_002','李同学',0),
(3,'demo_003','王同学',0),(4,'demo_004','管理员',1);

-- 拾物（先入库，等失物来匹配）
INSERT INTO item_found (user_id,title,category,description,location,found_time,contact,status) VALUES
(2,'黑色雨伞','其他','伞柄有一道裂痕，伞面纯黑','图书馆三楼自习区',DATE_SUB(NOW(),INTERVAL 1 DAY),'李同学 138****1111',0),
(3,'校园一卡通','证件','姓名张*，学号2021开头','第一食堂二楼',DATE_SUB(NOW(),INTERVAL 2 DAY),'王同学 139****2222',0),
(2,'白色AirPods','电子产品','右耳有轻微划痕，盒子贴了卡通贴纸','体育馆羽毛球场',DATE_SUB(NOW(),INTERVAL 3 DAY),'李同学 138****1111',0),
(4,'高等数学教材','书籍','封面写有“计科2101 刘”，内页有笔记','教学楼A302',DATE_SUB(NOW(),INTERVAL 4 DAY),'失物招领处',0),
(3,'一串宿舍钥匙','钥匙','三把钥匙，挂蓝色小熊挂件','第二食堂门口',DATE_SUB(NOW(),INTERVAL 5 DAY),'王同学 139****2222',0),
(2,'红色耐克水杯','其他','杯身有Nike字样，750ml','操场东侧看台',DATE_SUB(NOW(),INTERVAL 6 DAY),'李同学 138****1111',0),
(4,'黑色双肩包','其他','内有笔记本和充电器','图书馆一楼大厅',DATE_SUB(NOW(),INTERVAL 2 DAY),'失物招领处',0);

-- 失物（分布最近 7 天）
INSERT INTO item_lost (user_id,title,category,description,location,lost_time,contact,status,create_time) VALUES
(1,'黑色雨伞','其他','纯黑色长柄伞，伞柄裂缝是我自己弄的','图书馆三楼',DATE_SUB(NOW(),INTERVAL 1 DAY),'张同学 137****3333',0,NOW()),
(1,'校园卡','证件','学号2021开头，姓名张*','第一食堂',DATE_SUB(NOW(),INTERVAL 2 DAY),'张同学 137****3333',0,NOW()),
(3,'AirPods','电子产品','白色无线耳机，盒子上有贴纸','体育馆',DATE_SUB(NOW(),INTERVAL 3 DAY),'王同学 139****2222',0,NOW()),
(4,'高数课本','书籍','同济第七版，写满笔记','教学楼A302',DATE_SUB(NOW(),INTERVAL 4 DAY),'刘同学 136****4444',0,NOW()),
(2,'宿舍钥匙','钥匙','三把钥匙加蓝色挂件','第二食堂',DATE_SUB(NOW(),INTERVAL 5 DAY),'李同学 138****1111',0,NOW()),
(1,'水杯','其他','红色耐克水杯750ml','操场',DATE_SUB(NOW(),INTERVAL 6 DAY),'张同学 137****3333',0,NOW()),
(3,'双肩包','其他','黑色，里面有联想笔记本','图书馆一楼',DATE_SUB(NOW(),INTERVAL 2 DAY),'王同学 139****2222',0,NOW()),
(2,'学生证','证件','姓名李*，2022级','教学楼B201',DATE_SUB(NOW(),INTERVAL 6 DAY),'李同学 138****1111',0,NOW()),
(4,'蓝牙音箱','电子产品','JBL灰色小方块','操场主席台',DATE_SUB(NOW(),INTERVAL 4 DAY),'刘同学 136****4444',0,NOW()),
(1,'眼镜','其他','黑框近视眼镜，度数400','图书馆二楼',DATE_SUB(NOW(),INTERVAL 3 DAY),'张同学 137****3333',0,NOW()),
(3,'钱包','其他','棕色皮质，内有少量现金和银行卡','第一食堂',DATE_SUB(NOW(),INTERVAL 5 DAY),'王同学 139****2222',0,NOW()),
(2,'运动手环','电子产品','小米手环8 黑色','体育馆更衣室',DATE_SUB(NOW(),INTERVAL 7 DAY),'李同学 138****1111',0,NOW());

-- 预置一条匹配记录（答辩兜底演示用）
INSERT IGNORE INTO match_record (lost_id,found_id,ai_score,ai_reason,match_type,status)
VALUES (1,1,0.95,'同为黑色雨伞，伞柄均有裂痕，地点均在图书馆三楼，时间相差不到12小时',1,1);
