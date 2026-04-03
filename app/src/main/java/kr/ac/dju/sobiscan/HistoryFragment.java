package kr.ac.dju.sobiscan;

import android.app.DatePickerDialog;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HistoryFragment extends Fragment {

    private TextView tvCurrentMonth, tvCategorySummary, tvTotalAmount;
    private ImageButton btnPrevMonth, btnNextMonth;
    private RecyclerView rvHistoryList;

    private ReceiptAdapter adapter;
    private Calendar currentCalendar;
    private boolean isDailyMode = false;

    public HistoryFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);

        tvCurrentMonth = view.findViewById(R.id.tv_current_month);
        tvCategorySummary = view.findViewById(R.id.tv_category_summary);
        tvTotalAmount = view.findViewById(R.id.tv_history_total_amount);
        btnPrevMonth = view.findViewById(R.id.btn_prev_month);
        btnNextMonth = view.findViewById(R.id.btn_next_month);
        rvHistoryList = view.findViewById(R.id.rv_history_list);

        rvHistoryList.setLayoutManager(new LinearLayoutManager(getActivity()));
        adapter = new ReceiptAdapter();
        rvHistoryList.setAdapter(adapter);

        currentCalendar = Calendar.getInstance();

        // 1. 날짜 텍스트 클릭 시: 달력 팝업
        tvCurrentMonth.setOnClickListener(v -> {
            int year = currentCalendar.get(Calendar.YEAR);
            int month = currentCalendar.get(Calendar.MONTH);
            int day = currentCalendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    getActivity(),
                    (view1, selectedYear, selectedMonth, selectedDay) -> {
                        currentCalendar.set(Calendar.YEAR, selectedYear);
                        currentCalendar.set(Calendar.MONTH, selectedMonth);
                        currentCalendar.set(Calendar.DAY_OF_MONTH, selectedDay);

                        isDailyMode = true;
                        loadData();
                    },
                    year, month, day);
            datePickerDialog.show();
        });

        // 2. 화살표 클릭 시 이동
        btnPrevMonth.setOnClickListener(v -> {
            currentCalendar.add(Calendar.MONTH, -1);
            isDailyMode = false;
            loadData();
        });

        btnNextMonth.setOnClickListener(v -> {
            currentCalendar.add(Calendar.MONTH, 1);
            isDailyMode = false;
            loadData();
        });

        // ========================================================
        // 🌟 내역 화면 스와이프 삭제 (DB 연동)
        // ========================================================
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder t) { return false; }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Receipt target = adapter.getItem(position);

                // 서버 DB 삭제 요청
                RetrofitClient.getClient().create(ApiService.class)
                        .deleteReceipt(target.getId()).enqueue(new Callback<BaseResponse<Void>>() {
                            @Override
                            public void onResponse(Call<BaseResponse<Void>> call, Response<BaseResponse<Void>> response) {
                                if (response.isSuccessful()) {
                                    adapter.removeAt(position);
                                    loadData(); // 삭제 후 총액 및 요약 갱신을 위해 리로드
                                    Toast.makeText(getActivity(), "삭제되었습니다.", Toast.LENGTH_SHORT).show();
                                }
                            }
                            @Override
                            public void onFailure(Call<BaseResponse<Void>> call, Throwable t) {
                                adapter.notifyItemChanged(position); // 실패 시 복구
                                Toast.makeText(getActivity(), "삭제 실패", Toast.LENGTH_SHORT).show();
                            }
                        });
            }
        }).attachToRecyclerView(rvHistoryList);

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        String displayTitle;
        String dateParam = null;
        String monthParam = null;

        if (isDailyMode) {
            SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.KOREA);
            dateParam = dbFormat.format(currentCalendar.getTime());
            displayTitle = new SimpleDateFormat("yyyy년 M월 d일", Locale.KOREA).format(currentCalendar.getTime());
        } else {
            SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM", Locale.KOREA);
            monthParam = dbFormat.format(currentCalendar.getTime());
            displayTitle = new SimpleDateFormat("yyyy년 M월", Locale.KOREA).format(currentCalendar.getTime());
        }

        tvCurrentMonth.setText(displayTitle);

        ApiService apiService = RetrofitClient.getClient().create(ApiService.class);
        // 🌟 검색어(keyword) 없이 날짜만 보내는 안정적인 원래 상태
        Call<BaseResponse<List<Receipt>>> call = apiService.getHistory(dateParam, monthParam);

        call.enqueue(new Callback<BaseResponse<List<Receipt>>>() {
            @Override
            public void onResponse(@NonNull Call<BaseResponse<List<Receipt>>> call, @NonNull Response<BaseResponse<List<Receipt>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    BaseResponse<List<Receipt>> res = response.body();
                    adapter.setList(res.data);
                    tvTotalAmount.setText(String.format("%,d 원", res.totalAmount));

                    if (res.data == null || res.data.isEmpty()) {
                        tvCategorySummary.setText(isDailyMode ? "이 날은 지출 내역이 없습니다." : "이번 달은 지출 내역이 없습니다.");
                    } else {
                        tvCategorySummary.setText(res.categorySummary + " 지출이 있었습니다.");
                    }
                } else {
                    clearUI();
                }
            }

            @Override
            public void onFailure(@NonNull Call<BaseResponse<List<Receipt>>> call, @NonNull Throwable t) {
                clearUI();
            }
        });
    }

    private void clearUI() {
        if (adapter != null) {
            adapter.setList(new ArrayList<>());
        }
        tvTotalAmount.setText("0 원");
        tvCategorySummary.setText(isDailyMode ? "이 날은 지출 내역이 없습니다." : "이번 달은 지출 내역이 없습니다.");
    }
}