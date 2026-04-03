package kr.ac.dju.sobiscan;


public class Receipt {

    // 🌟 이제 안드로이드가 아닌 MySQL 서버(DB)에서 고유 번호(Auto Increment)를 관리하게 됩니다.
    private int id;

    private String storeName; // 상호명
    private int amount;       // 금액
    private String date;      // 날짜 (YYYY-MM-DD 형식)
    private String category;  // 카테고리

    // 생성자 (Constructor)
    public Receipt(String storeName, int amount, String date, String category) {
        this.storeName = storeName;
        this.amount = amount;
        this.date = date;
        this.category = category;
    }

    // Getter와 Setter (나중에 Retrofit과 Gson이 JSON으로 변환할 때 필요함)
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }

    public int getAmount() { return amount; }
    public void setAmount(int amount) { this.amount = amount; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
}