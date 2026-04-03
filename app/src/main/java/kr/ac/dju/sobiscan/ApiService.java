package kr.ac.dju.sobiscan;

import java.util.List;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    // 1. [사진 전송] 영수증 1개를 받을 때 -> <Receipt> 사용
    @Multipart
    @POST("upload")
    Call<BaseResponse<Receipt>> uploadReceipt(@Part MultipartBody.Part image);

    // 2. [대시보드] 영수증 여러 개(리스트)를 받을 때 -> <List<Receipt>> 사용
    @GET("receipts")
    Call<BaseResponse<List<Receipt>>> getReceipts();

    // 3. [통계] 카테고리 요약 여러 개(리스트)를 받을 때 -> <List<CategorySummary>> 사용
    @GET("statistics")
    Call<BaseResponse<List<CategorySummary>>> getStatistics(@Query("month") String month);


    @POST("add")
    Call<BaseResponse<Void>> addReceiptManual(@Body Receipt receiptData);

    @DELETE("delete/{id}")
    Call<BaseResponse<Void>> deleteReceipt(@Path("id") int id);



    // 4. [월별/일별 내역] 특정 날짜 영수증 여러 개를 받을 때 -> <List<Receipt>> 사용
    @GET("history")
    Call<BaseResponse<List<Receipt>>> getHistory(
            @Query("date") String date,
            @Query("month") String month


    );
}