package jp.ac.meijou.android.meijo_mobliea_progress;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import jp.ac.meijou.android.meijo_mobliea_progress.data.ProgressRepository;
import jp.ac.meijou.android.meijo_mobliea_progress.ui.CategoryEditActivity;
import jp.ac.meijou.android.meijo_mobliea_progress.ui.CategoryListFragment;
import jp.ac.meijou.android.meijo_mobliea_progress.ui.HomeFragment;
import jp.ac.meijou.android.meijo_mobliea_progress.ui.StatsFragment;

/**
 * アプリの土台。下部ナビゲーションで
 * ホーム／カテゴリ一覧／記録 の3画面（Fragment）を切り替える。
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        new ProgressRepository(this).seedSampleDataIfEmpty();

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment fragment;
            int itemId = item.getItemId();
            if (itemId == R.id.nav_categories) {
                fragment = new CategoryListFragment();
            } else if (itemId == R.id.nav_stats) {
                fragment = new StatsFragment();
            } else {
                fragment = new HomeFragment();
            }
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, fragment)
                    .commit();
            return true;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }

        findViewById(R.id.addCategoryFab).setOnClickListener(view ->
                startActivity(new Intent(this, CategoryEditActivity.class)));
    }
}
