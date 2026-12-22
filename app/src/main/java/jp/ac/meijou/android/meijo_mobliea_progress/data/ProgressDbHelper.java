package jp.ac.meijou.android.meijo_mobliea_progress.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLiteデータベースの作成担当。
 * テーブル構成は DESIGN.md の「データ設計」を参照。
 * 共通部分を親テーブルに、種類固有の部分を子テーブルに分けている。
 */
public class ProgressDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "progress.db";
    private static final int DB_VERSION = 1;

    public ProgressDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // 外部キー制約（ON DELETE CASCADEなど）を有効にする。
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE progresses ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "kind TEXT NOT NULL,"
                + "title TEXT NOT NULL,"
                + "memo TEXT NOT NULL DEFAULT '',"
                + "color INTEGER NOT NULL DEFAULT 0,"
                + "deadline INTEGER,"
                + "created_at INTEGER NOT NULL,"
                + "archived_at INTEGER,"
                + "sort_order INTEGER NOT NULL DEFAULT 0"
                + ")");

        db.execSQL("CREATE TABLE habit_progresses ("
                + "id INTEGER PRIMARY KEY REFERENCES progresses(id) ON DELETE CASCADE,"
                + "schedule_type TEXT NOT NULL,"
                + "weekdays INTEGER NOT NULL DEFAULT 0,"
                + "target_per_week INTEGER NOT NULL DEFAULT 0"
                + ")");

        db.execSQL("CREATE TABLE goal_progresses ("
                + "id INTEGER PRIMARY KEY REFERENCES progresses(id) ON DELETE CASCADE,"
                + "measure_type TEXT NOT NULL,"
                + "unit TEXT NOT NULL DEFAULT ''"
                + ")");

        db.execSQL("CREATE TABLE progress_items ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "progress_id INTEGER NOT NULL REFERENCES progresses(id) ON DELETE CASCADE,"
                + "title TEXT NOT NULL,"
                + "memo TEXT NOT NULL DEFAULT '',"
                + "deadline INTEGER,"
                + "created_at INTEGER NOT NULL,"
                + "archived_at INTEGER,"
                + "sort_order INTEGER NOT NULL DEFAULT 0"
                + ")");

        db.execSQL("CREATE TABLE goal_items ("
                + "id INTEGER PRIMARY KEY REFERENCES progress_items(id) ON DELETE CASCADE,"
                + "target_value REAL,"
                + "completed_at INTEGER"
                + ")");

        db.execSQL("CREATE TABLE activity_logs ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "progress_id INTEGER NOT NULL REFERENCES progresses(id) ON DELETE CASCADE,"
                + "item_id INTEGER REFERENCES progress_items(id) ON DELETE CASCADE,"
                + "log_type TEXT NOT NULL,"
                + "amount REAL,"
                + "exp_gained INTEGER NOT NULL DEFAULT 0,"
                + "occurred_at INTEGER NOT NULL,"
                + "note TEXT NOT NULL DEFAULT ''"
                + ")");

        db.execSQL("CREATE INDEX idx_items_progress ON progress_items(progress_id)");
        db.execSQL("CREATE INDEX idx_logs_item ON activity_logs(item_id)");
        db.execSQL("CREATE INDEX idx_logs_progress ON activity_logs(progress_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // まだバージョン1のみ。将来テーブルを変更するときはここに移行処理を書く。
    }
}
