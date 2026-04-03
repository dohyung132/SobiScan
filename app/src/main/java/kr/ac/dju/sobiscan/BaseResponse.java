package kr.ac.dju.sobiscan;

// 📦 <T> 자리에 어떤 데이터든 들어갈 수 있는 마법의 상자
public class BaseResponse<T> {
    public String status;
    public T data;

    // 🌟 History(월별/일별 내역) API에서만 추가로 쓰는 보너스 데이터들!
    // Gson은 똑똑해서 다른 화면(홈, 통계)에서 이 값이 안 넘어오면 그냥 무시합니다. (앱이 안 터짐!)
    public int thisMonthTotal;
    public String comment;
    public int totalAmount;
    public String categorySummary;
}