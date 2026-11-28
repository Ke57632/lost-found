# 校园失物招领智能匹配系统 UML 图

本目录存放项目的 PlantUML 源文件（`.puml`）和已导出的 PNG 图片，可直接放入课程设计/毕业设计文档。

## 图表清单

| 编号 | 文件 | 图类型 | 说明 |
| --- | --- | --- | --- |
| 01 | `01-用例图.puml` | 用例图 | 学生、管理员、DeepSeek 服务与系统功能边界 |
| 02 | `02-领域类图.puml` | 类图 | 用户、失物、拾物、匹配、认领、消息实体及关系 |
| 03 | `03-时序图-发布与AI匹配.puml` | 时序图 | 发布失物后异步触发 AI 语义匹配的完整调用链 |
| 04 | `04-时序图-认领审批与核销.puml` | 时序图 | 认领申请、审核、生成核销码、核销归还 |
| 05 | `05-活动图-发布物品.puml` | 活动图 | 发布失物/拾物的业务活动与 AI 降级分支 |
| 06 | `06-活动图-认领流程.puml` | 活动图 | 认领申请、审核、线下交接与核销 |
| 07 | `07-状态图-物品与认领.puml` | 状态图 | 物品状态机与认领记录状态机 |
| 08 | `08-部署图.puml` | 部署图 | H5、Spring Boot、MySQL、Redis、DeepSeek 的部署关系 |
| 09 | `09-ER图.puml` | ER 图 | 六张核心业务表的字段与逻辑外键关系 |

> 附件 PDF 只给出了 PlantUML 的使用步骤，没有限定必须绘制哪几种图。本目录按软件工程常用视图补齐，使用时可根据任务书要求选取其中几张。

## 在 IDEA 中查看和导出

1. 在 IDEA 中安装插件 **PlantUML Integration**（`File -> Settings -> Plugins`，搜索 PlantUML）。
2. 打开本目录下任意 `.puml` 文件，右侧会自动显示预览图。
3. 在预览图上右键，选择 **Save Diagram As...**，可保存为 PNG/SVG。
4. 如果预览没有自动出现，右键 `.puml` 文件，选择 **PlantUML -> Show Diagram**。

## 重新生成 PNG（可选）

如果修改了 `.puml` 文件，可以使用 PlantUML jar 重新导出：

```powershell
java -DPLANTUML_LIMIT_SIZE=10000 -jar plantuml.jar -charset UTF-8 -tpng *.puml
```

本目录中的 PNG 已按 150 dpi 导出，可直接插入 Word。

## 说明

- 类图和 ER 图依据后端实体字段绘制；代码中通过 `userId`、`lostId`、`foundId` 等字段维护关联，未使用 JPA 双向关联或数据库级外键约束。
- 时序图中的 AI 匹配为异步流程：发布接口先返回，事务提交后由 `ItemPublishedListener` 在线程池中调用 `MatchService`；AI 不可用时自动降级为 `RuleMatchScorer` 规则匹配。
- 认领状态：`0` 待审核、`1` 已通过、`2` 已驳回、`3` 已完成；物品状态：`0` 待匹配/待认领、`1` 已匹配、`2` 已归还、`3` 已关闭。
