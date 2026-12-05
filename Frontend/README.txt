互助环 LoopShare 前端演示
1. 解压后双击 index.html，或使用 VS Code Live Server。
2. pages/page0.html：首页、详情、发布；page1.html：登录、闲置广场、交换、订单、面交；page2.html：技能、租赁、捐赠、集市、消息、个人中心；page3.html：后台。
3. 修改 pages 中的文件后，在项目目录运行 python build.py，再刷新 index.html。pages.js 是生成文件。
4. 当前为原设计稿的模拟交互，不包含真实后端、数据库或身份认证。远程物品图片需联网，加载失败时显示占位图。
