package vn.edu.dlu.ctk47c.engmastery.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import vn.edu.dlu.ctk47c.engmastery.MainActivity;
import vn.edu.dlu.ctk47c.engmastery.R;
// điều hướng giữa đăng nhập và đăng kí
public class AuthActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);   // Dùng đúng XML của bạn

        // Mặc định mở LoginFragment
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.auth_container, new LoginFragment())
                    .commit();
        }
    }

    // Gọi từ LoginFragment để chuyển sang Register
    public void showRegisterFragment() {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.auth_container, new RegisterFragment())
                .addToBackStack(null)
                .commit();
    }

    // Gọi từ RegisterFragment để quay lại Login
    public void showLoginFragment() {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.auth_container, new LoginFragment())
                .commit();
    }

    // Sau khi đăng nhập thành công (gọi từ LoginFragment hoặc RegisterFragment)
    public void navigateToMain() {
        startActivity(new Intent(this, MainActivity.class));
        finishAffinity(); // Đóng tất cả Activity auth
    }
}