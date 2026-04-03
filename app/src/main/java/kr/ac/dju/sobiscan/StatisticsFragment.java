package kr.ac.dju.sobiscan;

import android.graphics.Color;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StatisticsFragment extends Fragment {

    private PieChart pieChart;
    private TextView tvStatSubtitle, tvInsightMessage;
    private ImageButton btnPrev, btnNext; // 🌟 추가된 버튼들
    private Calendar currentCalendar;    // 🌟 현재 보고 있는 달 저장



    public StatisticsFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_statistics, container, false);

        pieChart = view.findViewById(R.id.pie_chart_category);
        tvStatSubtitle = view.findViewById(R.id.tv_stat_subtitle);
        tvInsightMessage = view.findViewById(R.id.tv_insight_message);

        // 🌟 레이아웃에서 버튼 찾아오기
        btnPrev = view.findViewById(R.id.btn_prev_stat);
        btnNext = view.findViewById(R.id.btn_next_stat);

        // 1. 현재 날짜 기준으로 캘린더 초기화
        currentCalendar = Calendar.getInstance();

        // 2. 화살표 버튼 클릭 이벤트 설정
        btnPrev.setOnClickListener(v -> {
            currentCalendar.add(Calendar.MONTH, -1); // 한 달 전으로
            loadStatisticsData();
        });

        btnNext.setOnClickListener(v -> {
            currentCalendar.add(Calendar.MONTH, 1);  // 한 달 후로
            loadStatisticsData();
        });

        // 차트 디자인 설정 함수 호출
        setupPieChart();

        return view;
    }

    private void setupPieChart() {
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.WHITE);
        pieChart.setCenterText("카테고리 비율");
        pieChart.setCenterTextSize(16f);
        pieChart.getLegend().setEnabled(true);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStatisticsData();
    }

    // ========================================================
    // 🌟 선택된 월에 맞춰 통계 데이터를 가져오는 로직
    // ========================================================
    private void loadStatisticsData() {
        // 1. 서버 전송용 포맷 (예: 2026-03)
        SimpleDateFormat dbFormat = new SimpleDateFormat("yyyy-MM", Locale.KOREA);
        String targetMonth = dbFormat.format(currentCalendar.getTime());

        // 2. 제목 텍스트 업데이트 (예: 2026년 3월 기준)
        SimpleDateFormat titleFormat = new SimpleDateFormat("yyyy년 M월 기준", Locale.KOREA);
        tvStatSubtitle.setText(titleFormat.format(currentCalendar.getTime()));

        // 3. 통신 센터에서 ApiService 호출
        ApiService apiService = RetrofitClient.getClient().create(ApiService.class);

        // 🌟 주문하기: "서버야, {targetMonth} 통계 좀 줘!"
        Call<BaseResponse<List<CategorySummary>>> call = apiService.getStatistics(targetMonth);

        call.enqueue(new Callback<BaseResponse<List<CategorySummary>>>() {
            @Override
            public void onResponse(Call<BaseResponse<List<CategorySummary>>> call, Response<BaseResponse<List<CategorySummary>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    BaseResponse<List<CategorySummary>> res = response.body();

                    // 1. 차트 그리기 로직 (기존 코드)
                    updateChart(res.data);

                    // 2. 🌟 서버가 보내준 비교 코멘트 띄우기!
                    // (XML에 코멘트용 TextView가 tv_stats_comment 라고 가정)
                    if (res.comment != null) {
                        tvInsightMessage.setText("💡 " + res.comment);
                    }

                } else {
                    Toast.makeText(getActivity(), "통계 불러오기 실패", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onFailure(@NonNull Call<BaseResponse<List<CategorySummary>>> call, @NonNull Throwable t) {
                updateChart(new ArrayList<>());
                Toast.makeText(getContext(), "통신 실패: 서버 연결을 확인하세요.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateChart(List<CategorySummary> categorySummaries) {
        if (categorySummaries == null || categorySummaries.isEmpty()) {
            pieChart.clear();
            tvInsightMessage.setText("💡 선택하신 월의 지출 내역이 없습니다.");
            return;
        }

        ArrayList<PieEntry> entries = new ArrayList<>();
        int maxAmount = 0;
        String maxCategory = "";

        for (CategorySummary cs : categorySummaries) {
            entries.add(new PieEntry(cs.amount, cs.category));

            if (cs.amount > maxAmount) {
                maxAmount = cs.amount;
                maxCategory = cs.category;
            }
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextSize(14f);
        dataSet.setValueTextColor(Color.BLACK);

        PieData data = new PieData(dataSet);
        pieChart.setData(data);
        pieChart.invalidate(); // 차트 새로고침

        tvInsightMessage.setText("💡 " + maxCategory + " 지출이 가장 많습니다. 예산 관리에 참고하세요!");
    }
}