USE lost_and_found;

INSERT INTO sys_user (id,username,password,openid,nickname,role) VALUES
(1,'zhangsan','pbkdf2$120000$UZwPQhBSytLJCoGlcAv8EQ==$CyipwrrS9uGtQ6W6oAOu3f5Vh/30v7gu76fFLaz5Opc=','demo_001','张同学',0),
(2,'lisi','pbkdf2$120000$N+Z2L6C9+vBtoswFZXkV0A==$JxQsQPWam/x/yiNUuhIlnWX5vVjYLxeUN0pH6475PRg=','demo_002','李同学',0),
(3,'wangwu','pbkdf2$120000$Tny76awIqhLDI7TYNQSHiA==$X6hBionCm8QPfS+qVAstB/FnLhm96+JeGqDU+CelYHU=','demo_003','王同学',0),
(4,'admin','pbkdf2$120000$QOpYxbfnh1rdAP2favdpEw==$bQWvC+Ol4U8sZjchCYMzG4xKqjbgu383Briq5LfS3lU=','demo_004','管理员',1);

-- 拾物（先入库，等失物来匹配）
INSERT INTO item_found (user_id,title,category,description,location,found_time,contact,image_url,status) VALUES
(2,'黑色雨伞','其他','伞柄有一道裂痕，伞面纯黑','图书馆三楼自习区',DATE_SUB(NOW(),INTERVAL 1 DAY),'李同学 138****1111','http://localhost:8080/demo/found-1.svg',0),
(3,'校园一卡通','证件','姓名张*，学号2021开头','第一食堂二楼',DATE_SUB(NOW(),INTERVAL 2 DAY),'王同学 139****2222','http://localhost:8080/demo/found-2.svg',0),
(2,'白色AirPods','电子产品','右耳有轻微划痕，盒子贴了卡通贴纸','体育馆羽毛球场',DATE_SUB(NOW(),INTERVAL 3 DAY),'李同学 138****1111','http://localhost:8080/demo/found-3.svg',0),
(4,'高等数学教材','书籍','封面写有“计科2101 刘”，内页有笔记','教学楼A302',DATE_SUB(NOW(),INTERVAL 4 DAY),'失物招领处','http://localhost:8080/demo/found-4.svg',0),
(3,'一串宿舍钥匙','钥匙','三把钥匙，挂蓝色小熊挂件','第二食堂门口',DATE_SUB(NOW(),INTERVAL 5 DAY),'王同学 139****2222','http://localhost:8080/demo/found-5.svg',0),
(2,'红色耐克水杯','其他','杯身有Nike字样，750ml','操场东侧看台',DATE_SUB(NOW(),INTERVAL 6 DAY),'李同学 138****1111','http://localhost:8080/demo/found-6.svg',0),
(4,'黑色双肩包','其他','内有笔记本和充电器','图书馆一楼大厅',DATE_SUB(NOW(),INTERVAL 2 DAY),'失物招领处','http://localhost:8080/demo/found-7.svg',0);

-- 失物（分布最近 7 天）
INSERT INTO item_lost (user_id,title,category,description,location,lost_time,contact,image_url,status,create_time) VALUES
(1,'黑色雨伞','其他','纯黑色长柄伞，伞柄裂缝是我自己弄的','图书馆三楼',DATE_SUB(NOW(),INTERVAL 1 DAY),'张同学 137****3333','http://localhost:8080/demo/lost-1.svg',0,NOW()),
(1,'校园卡','证件','学号2021开头，姓名张*','第一食堂',DATE_SUB(NOW(),INTERVAL 2 DAY),'张同学 137****3333','http://localhost:8080/demo/lost-2.svg',0,NOW()),
(3,'AirPods','电子产品','白色无线耳机，盒子上有贴纸','体育馆',DATE_SUB(NOW(),INTERVAL 3 DAY),'王同学 139****2222','http://localhost:8080/demo/lost-3.svg',0,NOW()),
(4,'高数课本','书籍','同济第七版，写满笔记','教学楼A302',DATE_SUB(NOW(),INTERVAL 4 DAY),'刘同学 136****4444','http://localhost:8080/demo/lost-4.svg',0,NOW()),
(2,'宿舍钥匙','钥匙','三把钥匙加蓝色挂件','第二食堂',DATE_SUB(NOW(),INTERVAL 5 DAY),'李同学 138****1111','http://localhost:8080/demo/lost-5.svg',0,NOW()),
(1,'水杯','其他','红色耐克水杯750ml','操场',DATE_SUB(NOW(),INTERVAL 6 DAY),'张同学 137****3333','http://localhost:8080/demo/lost-6.svg',0,NOW()),
(3,'双肩包','其他','黑色，里面有联想笔记本','图书馆一楼',DATE_SUB(NOW(),INTERVAL 2 DAY),'王同学 139****2222','http://localhost:8080/demo/lost-7.svg',0,NOW()),
(2,'学生证','证件','姓名李*，2022级','教学楼B201',DATE_SUB(NOW(),INTERVAL 6 DAY),'李同学 138****1111','http://localhost:8080/demo/lost-8.svg',0,NOW()),
(4,'蓝牙音箱','电子产品','JBL灰色小方块','操场主席台',DATE_SUB(NOW(),INTERVAL 4 DAY),'刘同学 136****4444','http://localhost:8080/demo/lost-9.svg',0,NOW()),
(1,'眼镜','其他','黑框近视眼镜，度数400','图书馆二楼',DATE_SUB(NOW(),INTERVAL 3 DAY),'张同学 137****3333','http://localhost:8080/demo/lost-10.svg',0,NOW()),
(3,'钱包','其他','棕色皮质，内有少量现金和银行卡','第一食堂',DATE_SUB(NOW(),INTERVAL 5 DAY),'王同学 139****2222','http://localhost:8080/demo/lost-11.svg',0,NOW()),
(2,'运动手环','电子产品','小米手环8 黑色','体育馆更衣室',DATE_SUB(NOW(),INTERVAL 7 DAY),'李同学 138****1111','http://localhost:8080/demo/lost-12.svg',0,NOW());

-- 预置一条匹配记录（答辩兜底演示用）
INSERT IGNORE INTO match_record (lost_id,found_id,ai_score,ai_reason,match_type,status)
VALUES (1,1,0.95,'同为黑色雨伞，伞柄均有裂痕，地点均在图书馆三楼，时间相差不到12小时',1,1);

-- 认领记录：覆盖「待审核 / 已通过 / 已核销」三种状态
INSERT IGNORE INTO claim_record
  (id,lost_id,found_id,claimant_id,keeper_id,claim_desc,status,audit_remark,verify_code,audit_time,complete_time,create_time)
VALUES
  (1,2,2,1,3,'校园卡姓名和学号都能对上，麻烦确认',1,NULL,'836521',DATE_SUB(NOW(),INTERVAL 2 DAY),NULL,DATE_SUB(NOW(),INTERVAL 3 DAY)),
  (2,3,3,3,2,'白色 AirPods，右耳有划痕，盒子贴了卡通贴纸',3,'核销完成，物品已归还','412907',DATE_SUB(NOW(),INTERVAL 3 DAY),DATE_SUB(NOW(),INTERVAL 1 DAY),DATE_SUB(NOW(),INTERVAL 4 DAY)),
  (3,5,5,2,3,'三把钥匙，蓝色小熊挂件',1,'已确认，请携带学生证到宿管处领取','654321',DATE_SUB(NOW(),INTERVAL 1 DAY),NULL,DATE_SUB(NOW(),INTERVAL 2 DAY));

-- 与认领状态保持一致
UPDATE item_lost  SET status=1 WHERE id=2;
UPDATE item_found SET status=1 WHERE id=2;
UPDATE item_lost  SET status=2 WHERE id=3;
UPDATE item_found SET status=2 WHERE id=3;
UPDATE item_lost  SET status=1 WHERE id=5;
UPDATE item_found SET status=1 WHERE id=5;

-- 站内消息演示数据
INSERT INTO notification (user_id,type,title,content,biz_type,biz_id,is_read,create_time) VALUES
(1,'match','AI 为你找到 1 条疑似拾物','失物《黑色雨伞》与拾物《黑色雨伞》相似度 95%，请前往「我的认领」查看','match',1,0,DATE_SUB(NOW(),INTERVAL 1 HOUR)),
(2,'match','你的拾物可能匹配到失主','拾物《黑色雨伞》与失物《黑色雨伞》相似度 95%，等待失主发起认领','match',1,1,DATE_SUB(NOW(),INTERVAL 2 HOUR)),
(3,'claim','收到新的认领申请','用户 张同学 申请认领你捡到的《校园一卡通》','claim',1,0,DATE_SUB(NOW(),INTERVAL 2 DAY)),
(1,'audit','认领申请已通过','你对《校园一卡通》的认领申请已通过，核销码 836521，请与拾主线下核销','claim',1,0,DATE_SUB(NOW(),INTERVAL 2 DAY)),
(2,'audit','认领已核销','《宿舍钥匙》已完成线下核销，感谢你的拾金不昧','claim',3,1,DATE_SUB(NOW(),INTERVAL 1 DAY));

