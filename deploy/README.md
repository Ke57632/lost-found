# 阿里云轻量应用服务器部署说明

目标：把系统部署到一台有公网 IP 的阿里云轻量应用服务器，别人可以通过浏览器直接访问。

推荐配置：

- 2 核 4G
- 40GB 系统盘
- Ubuntu 24.04
- 3M 以上带宽

如果学校提供云平台，优先使用学校平台，下面的步骤可以作为参考。

## 1. 购买与初始化

在阿里云轻量应用服务器控制台创建实例：

1. 镜像选择 `Ubuntu 24.04`。
2. 防火墙放行 `22`、`80`、`443`。
3. 不要对公网放行 `3306`、`6379`、`8080`。
4. 记录公网 IP、root 密码或 SSH 密钥。

本地连接服务器：

```powershell
ssh root@你的公网IP
```

## 2. 安装基础环境

Ubuntu 24.04 自带软件源可以直接安装 JDK 21：

```bash
sudo apt update
sudo apt install -y openjdk-21-jdk nginx mysql-server redis-server unzip
java -version
```

如果使用 Ubuntu 22.04 且没有 `openjdk-21-jdk`，用 Adoptium 安装 Temurin 21：

```bash
sudo apt install -y wget apt-transport-https gpg
wget -qO - https://packages.adoptium.net/artifactory/api/gpg/key/public \
  | sudo gpg --dearmor -o /etc/apt/keyrings/adoptium.gpg
echo "deb [signed-by=/etc/apt/keyrings/adoptium.gpg] https://packages.adoptium.net/artifactory/deb $(awk -F= '/^VERSION_CODENAME/{print $2}' /etc/os-release) main" \
  | sudo tee /etc/apt/sources.list.d/adoptium.list
sudo apt update
sudo apt install -y temurin-21-jdk
```

检查：

```bash
java -version
mysql --version
redis-server --version
nginx -v
```

## 3. 初始化 MySQL

> 先完成第 4 步的目录创建和第 5 步的 SQL 文件上传，再执行本节。`schema.sql` 会重建 `lost_and_found` 数据库，因此首次部署用 root 导入最稳妥。

导入建表脚本和演示数据：

```bash
sudo mysql < /opt/lostfound/schema.sql
sudo mysql < /opt/lostfound/demo_data.sql
sudo mysql < /opt/lostfound/upgrade-relative-image-url.sql
```

创建应用数据库账号：

```bash
sudo mysql
```

在 MySQL 中执行：

```sql
CREATE USER 'lostfound'@'localhost' IDENTIFIED BY '请替换为强密码';
GRANT ALL PRIVILEGES ON lost_and_found.* TO 'lostfound'@'localhost';
FLUSH PRIVILEGES;
EXIT;
```

> `demo_data.sql` 中的图片地址已经改成 `/demo/xxx.svg` 相对路径，前端通过 Nginx 的 `/demo/` 反向代理访问后端静态资源。

## 4. 创建运行用户和目录

```bash
sudo useradd -r -s /usr/sbin/nologin lostfound
sudo mkdir -p /opt/lostfound /opt/lostfound/uploads /var/www/lostfound
sudo chown -R lostfound:lostfound /opt/lostfound
sudo chown -R www-data:www-data /var/www/lostfound
```

## 5. 本地构建并上传

在本地 `D:\默认项目\LostAndFound-System` 执行：

```powershell
# 后端：-Pprod 会排除 application-local.yml，避免把本地 DeepSeek Key 打进 jar
cd backend
.\mvnw.cmd clean package -Pprod -DskipTests

# 前端
cd ..\frontend
npm install
npm run build:h5
```

上传到服务器：

```powershell
scp backend\target\lostfound-0.0.1-SNAPSHOT.jar root@你的公网IP:/opt/lostfound/lostfound.jar
scp sql\schema.sql root@你的公网IP:/opt/lostfound/schema.sql
scp sql\demo_data.sql root@你的公网IP:/opt/lostfound/demo_data.sql
scp sql\upgrade-relative-image-url.sql root@你的公网IP:/opt/lostfound/upgrade-relative-image-url.sql
scp deploy\nginx.conf deploy\lostfound.service deploy\lostfound.env.example root@你的公网IP:/opt/lostfound/
scp -r frontend\dist\build\h5\* root@你的公网IP:/var/www/lostfound/
```

如果 PowerShell 对 `*` 展开不友好，可以先把 `dist\build\h5` 整个目录上传，再在服务器上移动：

```powershell
scp -r frontend\dist\build\h5 root@你的公网IP:/tmp/lostfound-h5
```

服务器上：

```bash
sudo cp -r /tmp/lostfound-h5/* /var/www/lostfound/
sudo chown -R www-data:www-data /var/www/lostfound
```

## 6. 配置后端环境变量

复制模板并修改：

```bash
sudo cp /opt/lostfound/lostfound.env.example /opt/lostfound/lostfound.env
sudo nano /opt/lostfound/lostfound.env
```

示例：

```ini
DB_USER=lostfound
DB_PASSWORD=你的数据库密码
DEEPSEEK_API_KEY=
APP_UPLOAD_DIR=/opt/lostfound/uploads
APP_BASE_URL=http://你的公网IP
SPRING_PROFILES_ACTIVE=local
```

权限：

```bash
sudo chown lostfound:lostfound /opt/lostfound/lostfound.env
sudo chmod 600 /opt/lostfound/lostfound.env
```

## 7. 配置 systemd

把仓库里的 `deploy/lostfound.service` 上传或复制到服务器：

```bash
sudo cp /opt/lostfound/lostfound.service /etc/systemd/system/lostfound.service
sudo systemctl daemon-reload
sudo systemctl enable --now lostfound
sudo systemctl status lostfound
```

查看日志：

```bash
journalctl -u lostfound -f
```

测试后端：

```bash
curl http://127.0.0.1:8080/api/dashboard/overview
```

## 8. 配置 Nginx

```bash
sudo cp /opt/lostfound/nginx.conf /etc/nginx/sites-available/lostfound
sudo ln -sf /etc/nginx/sites-available/lostfound /etc/nginx/sites-enabled/lostfound
sudo rm -f /etc/nginx/sites-enabled/default
sudo nginx -t
sudo systemctl reload nginx
```

测试：

```bash
curl http://127.0.0.1/
curl http://127.0.0.1/api/dashboard/overview
```

浏览器访问：

```text
http://你的公网IP/
```

## 9. 防火墙

阿里云控制台防火墙只需放行：

- `22`：SSH
- `80`：HTTP
- `443`：HTTPS（如果配置证书）

不要放行 `3306`、`6379`、`8080`。MySQL 和 Redis 保持默认只监听 `127.0.0.1`，不要为了远程连接把 `bind-address` 改成 `0.0.0.0`，也不要关闭 Redis 的 `protected-mode`。

如果启用了 Ubuntu 的 ufw：

```bash
sudo ufw allow OpenSSH
sudo ufw allow 'Nginx Full'
sudo ufw enable
```

## 10. 常见问题

### 页面能打开，但接口 502

```bash
sudo systemctl status lostfound
journalctl -u lostfound -n 100 --no-pager
```

检查后端是否在 `127.0.0.1:8080` 监听：

```bash
ss -lntp | grep 8080
```

### 图片不显示

检查：

```bash
curl -I http://127.0.0.1/demo/lost-1.svg
```

如果 404，确认 `demo_data.sql` 中图片地址是 `/demo/...`，并且 Nginx 配置了 `/demo/` 反向代理。

### 数据库连接失败

检查 `lostfound.env` 中的 `DB_USER`、`DB_PASSWORD`，以及 MySQL 是否启动：

```bash
sudo systemctl status mysql
mysql -ulostfound -p -e "SELECT 1"
```

### 修改代码后如何更新

本地重新构建并上传 jar 和前端静态文件，然后：

```bash
sudo systemctl restart lostfound
sudo systemctl reload nginx
```

## 11. 上线后检查清单

- [ ] 首页能打开
- [ ] 数据大屏能加载 5 个指标和图表
- [ ] 登录 `admin / 123456` 成功
- [ ] 发布一条失物，3~5 秒后出现匹配
- [ ] 认领申请、审核、核销流程可走通
- [ ] 图片能正常显示
- [ ] 手机流量访问公网 IP 正常
- [ ] 后端 8080、MySQL 3306、Redis 6379 未对公网开放
