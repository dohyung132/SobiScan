# 📱 소비스캔 (SobiScan)
**Google Gemini AI 기반 지능형 영수증 분석 가계부**

사용자가 촬영한 영수증 사진을 AI가 자동으로 분석하여 상호명, 금액, 날짜, 카테고리를 분류하고 지출 통계를 제공하는 스마트 가계부 서비스입니다.

---

## ✨ 주요 기능 (Key Features)
- **📸 AI 영수증 스캔**: Gemini 2.5 Flash 모델을 활용해 영수증 이미지에서 텍스트 데이터 추출 및 자동 카테고리 분류.
- **📊 지출 통계 및 AI 코멘트**: 당월 지출 내역을 분석하고 지난달과 비교하여 AI가 맞춤형 소비 피드백 제공.
- **🔍 통합 검색**: 상호명 및 카테고리별 지출 내역 검색 기능.
- **📅 히스토리 관리**: 일별/월별 지출 내역 확인 및 수기 입력 기능.

---

## 🛠 기술 스택 (Tech Stack)

### **Frontend**
- **Language**: Java
- **IDE**: Android Studio
- **Library**: Retrofit2 (Network), Glide (Image Loading)

### **Backend**
- **Language**: Python (Flask)
- **Database**: MySQL
- **AI Model**: Google Gemini API (Generative Language)
- **Tunneling**: ngrok (Local server to Public URL)

---

## 🏗 시스템 구조 (System Architecture)



1. **Android App**: 영수증 촬영 및 서버로 이미지 전송 (Retrofit2).
2. **Flask Server**: 이미지 수신 후 Gemini API 호출 및 분석 결과 수신.
3. **Gemini AI**: 비정형 영수증 데이터에서 JSON 형태의 정형 데이터 추출.
4. **MySQL**: 분석된 데이터를 데이터베이스에 영구 저장 및 관리.

### **1. Database & Table 생성 쿼리**
```sql
CREATE DATABASE sobiscan_db;
USE sobiscan_db;

CREATE TABLE receipt_table (
    id INT AUTO_INCREMENT PRIMARY KEY,  -- 고유 번호
    storeName VARCHAR(255),             -- 상호명 (예: CU, 스타벅스)
    amount INT,                         -- 결제 금액
    date VARCHAR(20),                   -- 결제 날짜 (YYYY-MM-DD)
    category VARCHAR(50)                -- 카테고리 (식비, 카페 등)
);

## 🚀 실행 방법 (How to Run)

### **1. Backend Setup**
- `app.py` 실행 전 필요한 라이브러리 설치:
  ```bash
  pip install flask requests mysql-connector-python flask-cors
