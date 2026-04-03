package kr.ac.dju.sobiscan;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// 🌟 쓸데없는 import 싹 정리됨!
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ScannerActivity extends AppCompatActivity {

    private ImageView ivPreview;
    private TextInputEditText etStore, etAmount;
    private ChipGroup cgCategory;
    private Button btnSave;
    private ProgressBar progressBar;

    private String currentPhotoPath;
    private Uri photoUri;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scanner);

        ivPreview = findViewById(R.id.iv_receipt_preview);
        etStore = findViewById(R.id.et_store_name);
        etAmount = findViewById(R.id.et_amount);
        cgCategory = findViewById(R.id.cg_category);
        btnSave = findViewById(R.id.btn_save);
        progressBar = findViewById(R.id.progress_bar);

        dispatchTakePictureIntent();

        btnSave.setOnClickListener(v -> saveToServerDatabase());
    }

    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            File photoFile = null;
            try {
                photoFile = createImageFile();
            } catch (IOException ex) {
                Toast.makeText(this, "파일 생성 오류", Toast.LENGTH_SHORT).show();
            }
            if (photoFile != null) {
                photoUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
                startActivityForResult(takePictureIntent, 101);
            }
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(imageFileName, ".jpg", storageDir);
        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 101 && resultCode == RESULT_OK) {
            try {
                Bitmap bitmap = BitmapFactory.decodeFile(currentPhotoPath);
                bitmap = rotateImageIfRequired(bitmap, currentPhotoPath);
                ivPreview.setImageBitmap(bitmap);

                uploadImageToLinuxServer(currentPhotoPath);

            } catch (IOException e) {
                e.printStackTrace();
                Toast.makeText(this, "이미지 처리 중 오류 발생", Toast.LENGTH_SHORT).show();
                finish();
            }
        } else {
            finish();
        }
    }

    private Bitmap rotateImageIfRequired(Bitmap img, String selectedImage) throws IOException {
        ExifInterface ei = new ExifInterface(selectedImage);
        int orientation = ei.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);

        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                return rotateImage(img, 90);
            case ExifInterface.ORIENTATION_ROTATE_180:
                return rotateImage(img, 180);
            case ExifInterface.ORIENTATION_ROTATE_270:
                return rotateImage(img, 270);
            default:
                return img;
        }
    }

    private static Bitmap rotateImage(Bitmap img, int degree) {
        Matrix matrix = new Matrix();
        matrix.postRotate(degree);
        Bitmap rotatedImg = Bitmap.createBitmap(img, 0, 0, img.getWidth(), img.getHeight(), matrix, true);
        img.recycle();
        return rotatedImg;
    }

    // ========================================================
    // 🌟 통신 센터를 활용한 초간단 서버 전송 로직
    // ========================================================
    private void uploadImageToLinuxServer(String filePath) {
        progressBar.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);
        Toast.makeText(this, "제미나이 AI가 영수증을 분석 중입니다...", Toast.LENGTH_LONG).show();

        // 1. 보낼 사진 파일 준비
        File file = new File(filePath);
        RequestBody requestFile = RequestBody.create(MediaType.parse("image/jpeg"), file);
        MultipartBody.Part body = MultipartBody.Part.createFormData("image", file.getName(), requestFile);


        ApiService apiService = RetrofitClient.getClient().create(ApiService.class);
        Call<BaseResponse<Receipt>> call = apiService.uploadReceipt(body);

        // 3. 서버로 전송 및 응답 대기
        call.enqueue(new Callback<BaseResponse<Receipt>>() {
            @Override
            public void onResponse(Call<BaseResponse<Receipt>> call, Response<BaseResponse<Receipt>> response) {
                progressBar.setVisibility(View.GONE);
                btnSave.setEnabled(true);

                if (response.isSuccessful() && response.body() != null) {
                    BaseResponse<Receipt> serverResponse = response.body();

                    if ("success".equals(serverResponse.status) && serverResponse.data != null) {
                        etStore.setText(serverResponse.data.getStoreName());
                        etAmount.setText(String.valueOf(serverResponse.data.getAmount()));
                        Toast.makeText(ScannerActivity.this, "AI 분석 및 서버 저장 완료!", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(ScannerActivity.this, "서버 응답 오류 (분석 실패)", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<BaseResponse<Receipt>> call, Throwable t) {
                progressBar.setVisibility(View.GONE);
                btnSave.setEnabled(true);
                Toast.makeText(ScannerActivity.this, "통신 실패: 리눅스 서버를 확인하세요.", Toast.LENGTH_SHORT).show();
                t.printStackTrace();
            }
        });
    }

    private void saveToServerDatabase() {
        String store = etStore.getText().toString().trim();
        String amountStr = etAmount.getText().toString().trim();

        if (store.isEmpty() || amountStr.isEmpty()) {
            Toast.makeText(this, "상호명과 금액을 입력해주세요.", Toast.LENGTH_SHORT).show();
            return;
        }

        // 오늘 날짜 구하기
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.KOREA).format(new Date());

        // 보낼 데이터 상자 만들기 (카테고리는 일단 '기타'로 고정)
        Receipt manualData = new Receipt(store, Integer.parseInt(amountStr), today, "기타");

        // 통신 센터를 통해 서버의 /add 창구로 전송!
        ApiService apiService = RetrofitClient.getClient().create(ApiService.class);
        Call<BaseResponse<Void>> call = apiService.addReceiptManual(manualData);

        call.enqueue(new Callback<BaseResponse<Void>>() {
            @Override
            public void onResponse(Call<BaseResponse<Void>> call, Response<BaseResponse<Void>> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(ScannerActivity.this, "수기 입력 저장 완료!", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(ScannerActivity.this, "저장 실패", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<BaseResponse<Void>> call, Throwable t) {
                Toast.makeText(ScannerActivity.this, "통신 실패: 서버 확인", Toast.LENGTH_SHORT).show();
            }
        });
    }
}