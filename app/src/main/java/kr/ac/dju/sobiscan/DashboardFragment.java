package kr.ac.dju.sobiscan;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DashboardFragment extends Fragment {

    private ReceiptAdapter adapter;
    private TextView tvTotalExpense;
    private RecyclerView recyclerView;
    private ActivityResultLauncher<String> requestPermissionLauncher;

    // 홈 화면에서 숨긴 ID들을 저장할 리스트
    private List<String> hiddenIds = new ArrayList<>();

    public DashboardFragment() {}

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) startActivity(new Intent(getActivity(), ScannerActivity.class));
                    else Toast.makeText(getActivity(), "카메라 권한을 허용해야 합니다.", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);

        tvTotalExpense = view.findViewById(R.id.tv_total_expense);
        recyclerView = view.findViewById(R.id.rv_recent_list);

        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        adapter = new ReceiptAdapter();
        recyclerView.setAdapter(adapter);

        // 1. 앱을 켤 때 저장된 숨김 목록(ID들) 불러오기
        loadHiddenIds();

        // 2. 스와이프: 화면에서만 숨기기
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder t) { return false; }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Receipt target = adapter.getItem(position);

                // ID를 숨김 목록에 추가하고 영구 저장
                String idStr = String.valueOf(target.getId());
                if (!hiddenIds.contains(idStr)) {
                    hiddenIds.add(idStr);
                    saveHiddenIds();
                }

                adapter.removeAt(position); // 화면에서 즉시 제거

                // 🌟 주의: 여기서 총액 업데이트 함수를 부르지 않습니다!
                // 지워도 상단의 진짜 총액은 변하지 않고 유지됩니다.

                Toast.makeText(getActivity(), "홈 화면에서 숨겼습니다.", Toast.LENGTH_SHORT).show();
            }
        }).attachToRecyclerView(recyclerView);

        FloatingActionButton fab = view.findViewById(R.id.fab_scan);
        fab.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                startActivity(new Intent(getActivity(), ScannerActivity.class));
            } else {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA);
            }
        });

        FloatingActionButton fabManual = view.findViewById(R.id.fab_manual_input);
        fabManual.setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), ManualInputActivity.class));
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshList();
    }

    private void refreshList() {
        ApiService apiService = RetrofitClient.getClient().create(ApiService.class);
        Call<BaseResponse<List<Receipt>>> call = apiService.getReceipts();

        call.enqueue(new Callback<BaseResponse<List<Receipt>>>() {
            @Override
            public void onResponse(@NonNull Call<BaseResponse<List<Receipt>>> call, @NonNull Response<BaseResponse<List<Receipt>>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    BaseResponse<List<Receipt>> res = response.body(); // 만능 상자 꺼내기

                    // 🌟 3. 서버가 계산해서 보내준 진짜 '이번 달 총액'을 화면에 바로 꽂기!
                    tvTotalExpense.setText(String.format("%,d 원", res.thisMonthTotal));

                    List<Receipt> serverData = res.data;

                    if (adapter != null) {
                        // 4. 숨김 목록에 있는 ID는 제외하고 필터링
                        List<Receipt> filteredData = new ArrayList<>();
                        for (Receipt r : serverData) {
                            if (!hiddenIds.contains(String.valueOf(r.getId()))) {
                                filteredData.add(r);
                            }
                        }

                        // 최근 5개만 자르기
                        List<Receipt> recentData = filteredData.size() > 5 ? filteredData.subList(0, 5) : filteredData;
                        adapter.setList(recentData);
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<BaseResponse<List<Receipt>>> call, @NonNull Throwable t) {
                if (adapter != null) {
                    adapter.setList(new ArrayList<>());
                    tvTotalExpense.setText("0 원"); // 통신 실패 시 0원 처리
                }
            }
        });
    }

    // 5. 숨김 목록을 폰에 영구 저장하는 함수
    private void saveHiddenIds() {
        SharedPreferences prefs = getActivity().getSharedPreferences("sobiscan_prefs", Context.MODE_PRIVATE);
        prefs.edit().putString("hidden_ids", TextUtils.join(",", hiddenIds)).apply();
    }

    // 6. 폰에 저장된 숨김 목록을 불러오는 함수
    private void loadHiddenIds() {
        SharedPreferences prefs = getActivity().getSharedPreferences("sobiscan_prefs", Context.MODE_PRIVATE);
        String savedData = prefs.getString("hidden_ids", "");
        if (!savedData.isEmpty()) {
            hiddenIds = new ArrayList<>(Arrays.asList(savedData.split(",")));
        }
    }

    // ❌ 쓸모없어진 updateTotalAmount() 함수는 삭제했습니다!
}