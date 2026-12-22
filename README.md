# Meijo_MoblieA_Progress

やりたいこと・継続したいことを「進捗」としてゲーム感覚で支援するAndroidアプリ（Java）。

- 進捗はカテゴリごとに分け、カテゴリごとに「継続（HABIT）」と「目標（GOAL）」を設定する
- 例：「旅行」カテゴリ（GOAL）に「京都」「北海道」などのアイテムがあり、アイテムごとに完了を付ける
- 例：「日課」カテゴリ（HABIT・毎日）に「ランニング」「勉強」などのアイテムがあり、毎日アイテムごとに記録する
- 記録すると経験値が入り、レベルが上がる

設計の詳細は [DESIGN.md](DESIGN.md) を参照。

## 構成

```
app/src/main/java/jp/ac/meijou/android/meijo_mobliea_progress/
├─ model/    データの形（ProgressCategory, ProgressItem, ActivityLog など）
├─ data/     保存まわり（SQLite、ProgressRepository）
├─ domain/   ルール計算（連続記録、レベル、経験値）
└─ ui/       画面（Fragment、Activity、Adapter）
```

## 開発

- Android Studio でこのフォルダを開いて実行する
- 作業はブランチを切って Pull Request で入れる。master は常にビルドできる状態を保つ
- 計算ロジック（domain）の単体テストは `app/src/test/` にある
