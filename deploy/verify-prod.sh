#!/bin/bash
echo "=== mobile asset (index js) ==="
curl -s -o /dev/null -w "HTTP %{http_code} size=%{size_download}\n" http://127.0.0.1/m/assets/index-BrwTkRJK.js
echo "=== api login ==="
LOGIN=$(curl -s -X POST http://127.0.0.1/api/v1/auth/login -H "Content-Type: application/json" -d '{"username":"admin","password":"123456"}')
echo "$LOGIN" | head -c 100
echo ""
TOKEN=$(echo "$LOGIN" | sed -E 's/.*"accessToken":"([^"]+)".*/\1/')
echo "token len: ${#TOKEN}"
echo "=== api notices ==="
curl -s "http://127.0.0.1/api/v1/notices?page=1&size=3" -H "Authorization: Bearer $TOKEN" | head -c 150
echo ""
echo "=== api messages unread-count ==="
curl -s "http://127.0.0.1/api/v1/messages/unread-count" -H "Authorization: Bearer $TOKEN" | head -c 80
echo ""
echo "=== api stats/job-distribution ==="
curl -s "http://127.0.0.1/api/v1/stats/job-distribution" -H "Authorization: Bearer $TOKEN" | head -c 150
echo ""
echo "=== api stats/salary-trend ==="
curl -s "http://127.0.0.1/api/v1/stats/salary-trend?weeks=8" -H "Authorization: Bearer $TOKEN" | head -c 150
echo ""
echo "=== app log tail ==="
sudo tail -4 /var/log/workstudy/app.log
echo "ALL CHECKS DONE"
