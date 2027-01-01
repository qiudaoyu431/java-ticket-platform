INSERT IGNORE INTO knowledge_article (id,title,content,category,keywords,author_id) VALUES
(1,'VPN 连接失败排查','VPN 连接失败时先检查账号是否锁定，再确认客户端版本与证书有效期，最后查看网关日志。','network','vpn,连接,失败',1),
(2,'密码重置流程','忘记密码可在登录页点击忘记密码，通过邮箱验证码重置；连续输错 5 次账号锁定 30 分钟。','account','密码,重置,锁定',1),
(3,'打印机无法打印','检查打印机电源与纸张，重启打印服务，重新安装驱动后打印测试页。','hardware','打印机,打印,驱动',1);
