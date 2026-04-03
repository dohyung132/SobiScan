package kr.ac.dju.sobiscan;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ManualInputActivity extends AppCompatActivity {

    private EditText etStore, etAmount;
    private TextView tvDate;
    private Spinner spinnerCategory;
    private Button btnSave;

    // 카테고리 목록 (오타 방지!)
    private String[] categories = {"식비", "교통", "생활", "카페", "기타"};
    private Calendar calendar = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_manual_input);

        etStore = findViewById(R.id.et_manual_store);
        etAmount = findViewById(R.id.et_manual_amount);
        tvDate = findViewById(R.id.tv_manual_date);
        spinnerCategory = findViewById(R.id.spinner_manual_category);
        btnSave = findViewById(R.id.btn_manual_save);

        // ==========================================
        // 1. 카테고리 스피너(드롭다운) 세팅
        // ==========================================
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, categories);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);

        // ==========================================
        // 2. 날짜 기본값 세팅 & 달력 띄우기
        // ==========================================
        updateDateText(); // 오늘 날짜를 기본으로 띄워둠

        tvDate.setOnClickListener(v -> {
            new DatePickerDialog(ManualInputActivity.this, (view, year, month, dayOfMonth) -> {
                calendar.set(Calendar.YEAR, year);
                calendar.set(Calendar.MONTH, month);
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                updateDateText(); // 달력에서 고른 날짜로 글씨 바꾸기
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
        });

        // 3. 저장 버튼 클릭
        btnSave.setOnClickListener(v -> saveManualData());
    }

    // 날짜를 "2026-04-02" 포맷으로 바꿔주는 함수
    private void updateDateText() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.KOREA);
        tvDate.setText(sdf.format(calendar.getTime()));
    }

    private void saveManualData() {
        String store = etStore.getText().toString().trim();
        String amountStr = etAmount.getText().toString().trim();
        String date = tvDate.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();

        // 1. 빈칸 검사
        if (store.isEmpty() || amountStr.isEmpty()) {
            Toast.makeText(this, "상호명과 금액을 모두 입력해주세요.", Toast.LENGTH_SHORT).show();
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(amountStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "올바른 금액을 입력해주세요.", Toast.LENGTH_SHORT).show();
            return;
        }

        // ==========================================
        // 🌟 2. 0원 이하 입력 완벽 차단!
        // ==========================================
        if (amount <= 0) {
            Toast.makeText(this, "결제 금액은 1원 이상이어야 합니다.", Toast.LENGTH_SHORT).show();
            return; // 여기서 멈추고 서버로 안 보냄!
        }

        Receipt newReceipt = new Receipt(store, amount, date, category);

        ApiService apiService = RetrofitClient.getClient().create(ApiService.class);
        apiService.addReceiptManual(newReceipt).enqueue(new Callback<BaseResponse<Void>>() {
            @Override
            public void onResponse(Call<BaseResponse<Void>> call, Response<BaseResponse<Void>> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(ManualInputActivity.this, "저장 완료!", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(ManualInputActivity.this, "저장 실패 (서버 에러)", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<BaseResponse<Void>> call, Throwable t) {
                Toast.makeText(ManualInputActivity.this, "서버 연결 실패", Toast.LENGTH_SHORT).show();
            }
        });
    }
}