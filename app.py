import os
import json
import base64
import requests
import mysql.connector
from flask import Flask, request, jsonify
from datetime import datetime, timedelta

app = Flask(__name__)

# ⚠️ 주의: 실제 서비스 배포 시 API KEY는 환경변수로 숨기는 것이 좋습니다!
API_KEY = "YOUR_GEMINI_API_KEY"

db_config = {
    'host': 'localhost',
    'user': 'root',
    'password': 'iot',
    'database': 'sobiscan_db'
}

@app.route('/upload', methods=['POST'])
def upload_receipt():
    if 'image' not in request.files:
        return jsonify({"error": "이미지가 없습니다"}), 400

    file = request.files['image']
    img_data = file.read()
    print(f"\n[사진 도착] 용량: {len(img_data)} bytes")

    try:
        url = f"https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key={API_KEY}"
        prompt = '영수증 사진을 분석해서 다음 JSON 포맷으로만 답변해: {"storeName": "상호명", "amount": 15000, "date": "2026-04-01", "category": "식비"} - 카테고리는 [식비, 교통, 생활, 카페, 기타] 중 하나.'
        
        payload = {
            "contents": [{
                "parts": [
                    {"text": prompt},
                    {"inline_data": {"mime_type": "image/jpeg", "data": base64.b64encode(img_data).decode('utf-8')}}
                ]
            }]
        }
        
        response = requests.post(url, headers={'Content-Type': 'application/json'}, json=payload)
        response_data = response.json()
        
        if 'error' in response_data:
            return jsonify({"error": "제미나이 거절"}), 500

        raw_text = response_data['candidates'][0]['content']['parts'][0]['text']
        raw_text = raw_text.replace("```json", "").replace("```", "").strip()
        result = json.loads(raw_text)

        conn = mysql.connector.connect(**db_config)
        cursor = conn.cursor()
        sql = "INSERT INTO receipt_table (storeName, amount, date, category) VALUES (%s, %s, %s, %s)"
        values = (result['storeName'], result['amount'], result['date'], result['category'])
        cursor.execute(sql, values)
        conn.commit()
        last_id = cursor.lastrowid
        cursor.close()
        conn.close()

        return jsonify({"status": "success", "id": last_id, "data": result})

    except Exception as e:
        print(f"[업로드 에러]: {e}")
        return jsonify({"error": str(e)}), 500

@app.route('/add', methods=['POST'])
def add_receipt_manual():
    try:
        data = request.json
        print(f"\n[수기 입력 도착]: {data}")

        conn = mysql.connector.connect(**db_config)
        cursor = conn.cursor()
        sql = "INSERT INTO receipt_table (storeName, amount, date, category) VALUES (%s, %s, %s, %s)"
        values = (data['storeName'], data['amount'], data['date'], data['category'])
        cursor.execute(sql, values)
        conn.commit()
        cursor.close()
        conn.close()

        return jsonify({"status": "success", "data": {}})

    except Exception as e:
        print(f"[수기 입력 에러]: {e}")
        return jsonify({"error": str(e), "status": "error"}), 500
        
@app.route('/delete/<int:receipt_id>', methods=['DELETE'])
def delete_receipt(receipt_id):
    try:
        conn = mysql.connector.connect(**db_config)
        cursor = conn.cursor()
        
        sql = "DELETE FROM receipt_table WHERE id = %s"
        cursor.execute(sql, (receipt_id,))
        conn.commit()
        
        cursor.close()
        conn.close()
        print(f"[삭제 완료] ID: {receipt_id}")
        return jsonify({"status": "success", "message": "삭제되었습니다."})
    except Exception as e:
        print(f"[삭제 에러]: {e}")
        return jsonify({"error": str(e)}), 500

@app.route('/receipts', methods=['GET'])
def get_receipts():
    try:
        conn = mysql.connector.connect(**db_config)
        cursor = conn.cursor(dictionary=True) 
        
        cursor.execute("SELECT * FROM receipt_table ORDER BY id DESC")
        result = cursor.fetchall()
        
        current_month = datetime.now().strftime('%Y-%m')
        sql_total = f"SELECT SUM(amount) as total FROM receipt_table WHERE `date` LIKE '{current_month}%'"
        cursor.execute(sql_total)
        total_res = cursor.fetchone()
        
        real_total = int(total_res['total']) if total_res['total'] else 0
        
        cursor.close()
        conn.close()

        return jsonify({
            "status": "success", 
            "data": result, 
            "thisMonthTotal": real_total
        })

    except Exception as e:
        return jsonify({"error": str(e)}), 500

@app.route('/statistics', methods=['GET'])
def get_statistics():
    target_month = request.args.get('month')
    if not target_month:
        target_month = datetime.now().strftime('%Y-%m')
    
    try:
        conn = mysql.connector.connect(**db_config)
        cursor = conn.cursor(dictionary=True)

        query = f"SELECT category, SUM(amount) as amount FROM receipt_table WHERE `date` LIKE '{target_month}%' GROUP BY category"
        cursor.execute(query)
        this_month_stats = cursor.fetchall()
        this_month_total = sum(item['amount'] for item in this_month_stats)

        first_day = datetime.strptime(target_month + "-01", "%Y-%m-%d")
        last_month_date = first_day - timedelta(days=1)
        last_month = last_month_date.strftime('%Y-%m')

        query_last = f"SELECT SUM(amount) as total FROM receipt_table WHERE `date` LIKE '{last_month}%'"
        cursor.execute(query_last)
        last_month_res = cursor.fetchone()
        last_month_total = int(last_month_res['total']) if last_month_res['total'] else 0

        diff = this_month_total - last_month_total
        if last_month_total == 0:
            comment = f"지난달 기록이 없어서 비교할 수 없지만, 이번 달은 총 {this_month_total:,}원 지출하셨네요!"
        elif diff > 0:
            comment = f"저번 달({last_month})보다 {diff:,}원 더 쓰셨어요! 조금만 아껴보세요."
        elif diff < 0:
            comment = f"저번 달({last_month})보다 {abs(diff):,}원 덜 쓰셨네요! 아주 잘하고 계세요."
        else:
            comment = "저번 달과 똑같은 금액을 지출하셨네요. 알뜰한 소비 중!"

        cursor.close()
        conn.close()

        print(f"[통계] {target_month} 분석 완료: {comment}")

        return jsonify({
            "status": "success",
            "data": this_month_stats,
            "comment": comment
        })
    except Exception as e:
        print(f"[통계 에러]: {e}")
        return jsonify({"error": str(e), "status": "error"}), 500

@app.route('/history', methods=['GET'])
def get_history():
    date_param = request.args.get('date')
    month_param = request.args.get('month')
    search_param = request.args.get('search')
    
    try:
        conn = mysql.connector.connect(**db_config)
        cursor = conn.cursor(dictionary=True)

        if date_param:
            query_filter = f"`date` LIKE '%{date_param}%'"
        else:
            query_filter = f"`date` LIKE '%{month_param}%'"

        # 🌟 상호명과 카테고리 모두 검색하도록 복구 완료!
        if search_param:
            query_filter += f" AND (storeName LIKE '%{search_param}%' OR category LIKE '%{search_param}%')"

        sql_list = f"SELECT * FROM receipt_table WHERE {query_filter} ORDER BY `date` DESC"
        cursor.execute(sql_list)
        receipts = cursor.fetchall()

        sql_total = f"SELECT SUM(amount) as total FROM receipt_table WHERE {query_filter}"
        cursor.execute(sql_total)
        total_res = cursor.fetchone()
        total_amount = int(total_res['total']) if total_res['total'] and total_res['total'] != 'None' else 0

        sql_cat = f"SELECT DISTINCT category FROM receipt_table WHERE {query_filter} LIMIT 3"
        cursor.execute(sql_cat)
        cats = cursor.fetchall()
        cat_list = [c['category'] for c in cats if c['category']]
        cat_summary = ", ".join(cat_list) + " 등" if cat_list else "지출 없음"

        cursor.close()
        conn.close()

        return jsonify({
            "status": "success",
            "data": receipts,
            "totalAmount": total_amount,
            "categorySummary": cat_summary
        })
    except Exception as e:
        print(f"[내역 DB 에러]: {e}")
        return jsonify({"error": str(e), "status": "error"}), 500

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000)
