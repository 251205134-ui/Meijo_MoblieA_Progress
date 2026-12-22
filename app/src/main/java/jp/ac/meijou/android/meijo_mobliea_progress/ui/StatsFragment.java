package jp.ac.meijou.android.meijo_mobliea_progress.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import jp.ac.meijou.android.meijo_mobliea_progress.R;
import jp.ac.meijou.android.meijo_mobliea_progress.data.ProgressRepository;
import jp.ac.meijou.android.meijo_mobliea_progress.domain.LevelCalculator;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressCategory;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressItem;

/** 記録画面。累計の集計を表示する。バッジなどは第2段階でここに足す。 */
public class StatsFragment extends Fragment {

    private ProgressRepository repository;
    private TextView statsText;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new ProgressRepository(requireContext());
        statsText = view.findViewById(R.id.statsText);
    }

    @Override
    public void onResume() {
        super.onResume();
        int totalExp = repository.getTotalExp();
        int habitCategories = 0;
        int goalCategories = 0;
        int totalItems = 0;
        int completedItems = 0;
        for (ProgressCategory category : repository.getCategories(false)) {
            if (category.isHabit()) {
                habitCategories++;
            } else {
                goalCategories++;
            }
            for (ProgressItem item : repository.getItems(category.id)) {
                totalItems++;
                if (item.isCompleted()) {
                    completedItems++;
                }
            }
        }
        statsText.setText(
                "レベル：" + LevelCalculator.levelForExp(totalExp) + "\n"
                        + "累計経験値：" + totalExp + " EXP\n"
                        + "次のレベルまで：あと" + LevelCalculator.expToNextLevel(totalExp) + " EXP\n"
                        + "総記録回数：" + repository.getTotalLogCount() + "回\n"
                        + "継続カテゴリ：" + habitCategories + "件\n"
                        + "目標カテゴリ：" + goalCategories + "件\n"
                        + "アイテム総数：" + totalItems + "件\n"
                        + "完了した目標アイテム：" + completedItems + "件");
    }
}
