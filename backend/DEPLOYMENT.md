# Panduan Deployment VPS Ubuntu (PM2) & VPN WireGuard RT/RW Net

## 1. Arsitektur Jaringan
```text
[MikroTik ROS v7] (10.10.0.1) ──┐
                                 ├── WireGuard Tunnel (10.10.0.0/24) ──> [VPS Ubuntu]
[OLT C-Data SNMP] (10.10.0.10) ─┘                                          ├── Node.js Poller (30s) + Express REST API
                                                                           ├── MySQL 8.0 (netpulse_noc)
                                                                           └── Gemini API (@google/genai)
                                                                                   ▲
                                                                                   │ HTTPS + Bearer Token
                                                                                   ▼
                                                                        [Android App: NetPulse NOC]
```

---

## 2. Setup Node.js, MySQL, & PM2 di VPS Ubuntu (22.04 / 24.04)

```bash
# 1. Install Node.js 20 LTS, MySQL Server, dan PM2
curl -fsSL https://deb.nodesource.com/setup_20.x | sudo -E bash -
sudo apt update && sudo apt install -y nodejs mysql-server nginx iputils-ping
sudo npm install -g pm2

# 2. Buat Database & User MySQL
sudo mysql -e "CREATE USER IF NOT EXISTS 'netpulse'@'localhost' IDENTIFIED BY 'PASSWORD_KUAT_ANDA';"
sudo mysql -e "GRANT ALL PRIVILEGES ON netpulse_noc.* TO 'netpulse'@'localhost'; FLUSH PRIVILEGES;"
sudo mysql < backend/sql/schema.sql

# 3. Install Dependencies & Konfigurasi .env
cd backend
npm install --production
cp .env.example .env
nano .env
# Isi API_BEARER_TOKEN, DB_PASSWORD, MIKROTIK_PASS, OLT_SNMP_COMMUNITY, dan GEMINI_API_KEY

# 4. Jalankan dengan PM2 & Auto-start saat VPS reboot
mkdir -p logs
pm2 start ecosystem.config.js
pm2 save
pm2 startup
```

---

## 3. Konfigurasi WireGuard VPN (VPS <-> MikroTik RouterOS v7)

Agar VPS dapat melakukan polling IP lokal, MikroTik REST API, dan SNMP OLT C-Data dengan aman tanpa membuka port ke internet publik:

### A. Di VPS Ubuntu (`/etc/wireguard/wg0.conf`)
```bash
sudo apt install -y wireguard
wg genkey | tee vps_private.key | wg pubkey > vps_public.key
```
Isi `/etc/wireguard/wg0.conf`:
```ini
[Interface]
Address = 10.10.0.2/24
ListenPort = 51820
PrivateKey = <ISI_VPS_PRIVATE_KEY>

[Peer]
# MikroTik Core RT/RW Net
PublicKey = <ISI_MIKROTIK_WG_PUBLIC_KEY>
AllowedIPs = 10.10.0.1/32, 10.10.1.0/24, 192.168.88.0/24
PersistentKeepalive = 25
```
Aktifkan WireGuard di VPS:
```bash
sudo systemctl enable --now wg-quick@wg0
sudo wg show
```

### B. Di MikroTik RouterOS v7 (Terminal / Winbox)
```routeros
# 1. Buat Interface WireGuard
/interface wireguard add listen-port=51820 mtu=1420 name=wg-vps-noc

# 2. Pasang IP Tunnel & Peer ke VPS
/ip address add address=10.10.0.1/24 interface=wg-vps-noc
/interface wireguard peers add allowed-address=10.10.0.2/32 \
  endpoint-address=<IP_PUBLIK_VPS> endpoint-port=51820 \
  interface=wg-vps-noc persistent-keepalive=25 \
  public-key="<ISI_VPS_PUBLIC_KEY>"

# 3. Aktifkan REST API (RouterOS v7) hanya dari tunnel WireGuard
/ip service set www-ssl disabled=no address=10.10.0.2/32
/user group add name=noc-readonly policy=read,rest-api
/user add name=noc_monitor password="mikrotik_api_password" group=noc-readonly

# 4. Izinkan VPS akses SNMP OLT & Ping AP melalui wg-vps-noc
/ip firewall filter add chain=forward src-address=10.10.0.2 action=accept place-before=0
```

### C. Di OLT C-Data (CLI / Web NMS)
Aktifkan SNMP v2c Read-Only dan pastikan gateway/route di OLT mengarah ke MikroTik sehingga IP `10.10.0.2` (VPS) dapat mengakses UDP port `161`:
```text
snmp-agent community read public_rtrwnet
snmp-agent sys-info version v2c
```

---

## 4. Reverse Proxy HTTPS (Nginx + Certbot) untuk Aplikasi Android
```nginx
server {
    listen 80;
    server_name noc.domainanda.id;

    location / {
        proxy_pass http://127.0.0.1:3000;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }
}
```
Jalankan `sudo certbot --nginx -d noc.domainanda.id` lalu masukkan URL `https://noc.domainanda.id` beserta `API_BEARER_TOKEN` di menu **Pengaturan Server** pada aplikasi Android **NetPulse NOC**.
