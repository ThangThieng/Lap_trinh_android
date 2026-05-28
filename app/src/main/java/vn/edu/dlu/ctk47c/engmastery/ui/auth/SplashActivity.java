package vn.edu.dlu.ctk47c.engmastery.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import vn.edu.dlu.ctk47c.engmastery.MainActivity;
import vn.edu.dlu.ctk47c.engmastery.R;
// kiểm tra phiên bản đăng nhập khi mở app
public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Hiển thị logo và kiểm tra trạng thái đăng nhập sau 1.5 giây
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            checkUserStatus();
        }, 1500);
    }

    private void checkUserStatus() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        Intent intent;
        if (currentUser != null) {
            // Đã đăng nhập -> Vào Home (MainActivity)
            intent = new Intent(SplashActivity.this, MainActivity.class);
        } else {
            // Chưa đăng nhập -> Vào màn hình Login (AuthActivity)
            intent = new Intent(SplashActivity.this, AuthActivity.class);
        }
        startActivity(intent);
        finish();
    }
}