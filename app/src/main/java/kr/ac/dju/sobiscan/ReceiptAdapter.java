package kr.ac.dju.sobiscan;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class ReceiptAdapter extends RecyclerView.Adapter<ReceiptAdapter.ViewHolder> {

    private List<Receipt> receiptList = new ArrayList<>();

    public void setList(List<Receipt> list) {
        this.receiptList = list;
        notifyDataSetChanged();
    }

    // DashboardFragment에서 몇 번째 아이템을 스와이프했는지 물어보면, 그 위치의 데이터를 던져줍니다.
    public Receipt getItem(int position) {
        return receiptList.get(position);
    }

    // ========================================================
    // 🌟 여기서 에러 해결! 리스트(화면)에서만 항목을 제거해주는 함수입니다.
    // ========================================================
    public void removeAt(int position) {
        receiptList.remove(position); // 데이터 리스트에서 빼고
        notifyItemRemoved(position); // 화면에서 지우는 애니메이션 실행
        notifyItemRangeChanged(position, receiptList.size()); // 남은 항목들 순서 재정렬
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_receipt, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Receipt item = receiptList.get(position);
        holder.tvStore.setText(item.getStoreName());
        holder.tvDate.setText(item.getDate());
        holder.tvAmount.setText(String.format("%,d원", item.getAmount()));
    }

    @Override
    public int getItemCount() {
        return receiptList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStore, tvDate, tvAmount;
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStore = itemView.findViewById(R.id.tv_item_store);
            tvDate = itemView.findViewById(R.id.tv_item_date);
            tvAmount = itemView.findViewById(R.id.tv_item_amount);
        }
    }
}