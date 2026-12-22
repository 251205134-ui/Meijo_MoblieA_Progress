package jp.ac.meijou.android.meijo_mobliea_progress.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jp.ac.meijou.android.meijo_mobliea_progress.domain.ExpRules;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ActivityLog;
import jp.ac.meijou.android.meijo_mobliea_progress.model.LogType;
import jp.ac.meijou.android.meijo_mobliea_progress.model.MeasureType;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressCategory;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressItem;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ProgressKind;
import jp.ac.meijou.android.meijo_mobliea_progress.model.ScheduleType;

/**
 * 保存まわりの窓口。画面はSQLを直接触らず、必ずここを通す。
 * 親テーブルと子テーブルの対応（kindと子テーブルの組み合わせ）はここが保証する。
 */
public class ProgressRepository {

    private final ProgressDbHelper helper;

    public ProgressRepository(Context context) {
        this.helper = new ProgressDbHelper(context.getApplicationContext());
    }

    // ---------- カテゴリ ----------

    private static final String CATEGORY_SELECT =
            "SELECT p.id, p.kind, p.title, p.memo, p.color, p.deadline, p.created_at,"
                    + " p.archived_at, p.sort_order,"
                    + " h.schedule_type, h.weekdays, h.target_per_week,"
                    + " g.measure_type, g.unit"
                    + " FROM progresses p"
                    + " LEFT JOIN habit_progresses h ON h.id = p.id"
                    + " LEFT JOIN goal_progresses g ON g.id = p.id";

    /** カテゴリ一覧。includeArchived=falseならアーカイブ済みを除く。 */
    public List<ProgressCategory> getCategories(boolean includeArchived) {
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = CATEGORY_SELECT
                + (includeArchived ? "" : " WHERE p.archived_at IS NULL")
                + " ORDER BY p.sort_order, p.id";
        List<ProgressCategory> result = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                result.add(readCategory(cursor));
            }
        }
        return result;
    }

    public ProgressCategory getCategory(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(CATEGORY_SELECT + " WHERE p.id = ?",
                new String[]{String.valueOf(id)})) {
            if (cursor.moveToFirst()) {
                return readCategory(cursor);
            }
        }
        return null;
    }

    /** カテゴリを作成し、採番されたidを返す。親と子をまとめて入れる。 */
    public long insertCategory(ProgressCategory category) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("kind", category.kind.name());
            values.put("title", category.title);
            values.put("memo", category.memo);
            values.put("color", category.color);
            putNullableLong(values, "deadline", category.deadlineMillis);
            values.put("created_at", System.currentTimeMillis());
            values.put("sort_order", category.sortOrder);
            long id = db.insertOrThrow("progresses", null, values);
            insertCategoryChild(db, id, category);
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    /** カテゴリを更新する。種類（kind）は変更できない。 */
    public void updateCategory(ProgressCategory category) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("title", category.title);
            values.put("memo", category.memo);
            values.put("color", category.color);
            putNullableLong(values, "deadline", category.deadlineMillis);
            values.put("sort_order", category.sortOrder);
            db.update("progresses", values, "id = ?", new String[]{String.valueOf(category.id)});

            if (category.isHabit()) {
                ContentValues child = new ContentValues();
                child.put("schedule_type", category.scheduleType.name());
                child.put("weekdays", category.weekdays);
                child.put("target_per_week", category.targetPerWeek);
                db.update("habit_progresses", child, "id = ?",
                        new String[]{String.valueOf(category.id)});
            } else {
                ContentValues child = new ContentValues();
                child.put("measure_type", category.measureType.name());
                child.put("unit", category.unit);
                db.update("goal_progresses", child, "id = ?",
                        new String[]{String.valueOf(category.id)});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void insertCategoryChild(SQLiteDatabase db, long id, ProgressCategory category) {
        ContentValues child = new ContentValues();
        child.put("id", id);
        if (category.isHabit()) {
            child.put("schedule_type", category.scheduleType.name());
            child.put("weekdays", category.weekdays);
            child.put("target_per_week", category.targetPerWeek);
            db.insertOrThrow("habit_progresses", null, child);
        } else {
            child.put("measure_type", category.measureType.name());
            child.put("unit", category.unit);
            db.insertOrThrow("goal_progresses", null, child);
        }
    }

    public void archiveCategory(long id, boolean archived) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (archived) {
            values.put("archived_at", System.currentTimeMillis());
        } else {
            values.putNull("archived_at");
        }
        db.update("progresses", values, "id = ?", new String[]{String.valueOf(id)});
    }

    /** カテゴリを削除する。アイテムとログも外部キーのCASCADEで一緒に消える。 */
    public void deleteCategory(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete("progresses", "id = ?", new String[]{String.valueOf(id)});
    }

    private ProgressCategory readCategory(Cursor cursor) {
        ProgressCategory category = new ProgressCategory();
        category.id = cursor.getLong(0);
        category.kind = ProgressKind.valueOf(cursor.getString(1));
        category.title = cursor.getString(2);
        category.memo = cursor.getString(3);
        category.color = cursor.getInt(4);
        category.deadlineMillis = getNullableLong(cursor, 5);
        category.createdAtMillis = cursor.getLong(6);
        category.archivedAtMillis = getNullableLong(cursor, 7);
        category.sortOrder = cursor.getInt(8);
        if (!cursor.isNull(9)) {
            category.scheduleType = ScheduleType.valueOf(cursor.getString(9));
        }
        category.weekdays = cursor.getInt(10);
        category.targetPerWeek = cursor.getInt(11);
        if (!cursor.isNull(12)) {
            category.measureType = MeasureType.valueOf(cursor.getString(12));
        }
        category.unit = cursor.isNull(13) ? "" : cursor.getString(13);
        return category;
    }

    // ---------- アイテム ----------

    private static final String ITEM_SELECT =
            "SELECT i.id, i.progress_id, i.title, i.memo, i.deadline, i.created_at,"
                    + " i.archived_at, i.sort_order, gi.target_value, gi.completed_at"
                    + " FROM progress_items i"
                    + " LEFT JOIN goal_items gi ON gi.id = i.id";

    /** カテゴリ内のアイテム一覧（アーカイブ済みを除く）。 */
    public List<ProgressItem> getItems(long progressId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<ProgressItem> result = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(
                ITEM_SELECT + " WHERE i.progress_id = ? AND i.archived_at IS NULL"
                        + " ORDER BY i.sort_order, i.id",
                new String[]{String.valueOf(progressId)})) {
            while (cursor.moveToNext()) {
                result.add(readItem(cursor));
            }
        }
        return result;
    }

    /** カテゴリ内のアーカイブ済みアイテム一覧（復元用）。 */
    public List<ProgressItem> getArchivedItems(long progressId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<ProgressItem> result = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(
                ITEM_SELECT + " WHERE i.progress_id = ? AND i.archived_at IS NOT NULL"
                        + " ORDER BY i.sort_order, i.id",
                new String[]{String.valueOf(progressId)})) {
            while (cursor.moveToNext()) {
                result.add(readItem(cursor));
            }
        }
        return result;
    }

    public ProgressItem getItem(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(ITEM_SELECT + " WHERE i.id = ?",
                new String[]{String.valueOf(id)})) {
            if (cursor.moveToFirst()) {
                return readItem(cursor);
            }
        }
        return null;
    }

    /** アイテムを作成する。GOALカテゴリのときは goal_items にも行を作る。 */
    public long insertItem(ProgressItem item, ProgressKind kind) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("progress_id", item.progressId);
            values.put("title", item.title);
            values.put("memo", item.memo);
            putNullableLong(values, "deadline", item.deadlineMillis);
            values.put("created_at", System.currentTimeMillis());
            values.put("sort_order", item.sortOrder);
            long id = db.insertOrThrow("progress_items", null, values);
            if (kind == ProgressKind.GOAL) {
                ContentValues child = new ContentValues();
                child.put("id", id);
                putNullableDouble(child, "target_value", item.targetValue);
                putNullableLong(child, "completed_at", item.completedAtMillis);
                db.insertOrThrow("goal_items", null, child);
            }
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public void updateItem(ProgressItem item, ProgressKind kind) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("title", item.title);
            values.put("memo", item.memo);
            putNullableLong(values, "deadline", item.deadlineMillis);
            values.put("sort_order", item.sortOrder);
            db.update("progress_items", values, "id = ?", new String[]{String.valueOf(item.id)});
            if (kind == ProgressKind.GOAL) {
                ContentValues child = new ContentValues();
                putNullableDouble(child, "target_value", item.targetValue);
                db.update("goal_items", child, "id = ?", new String[]{String.valueOf(item.id)});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void archiveItem(long id, boolean archived) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (archived) {
            values.put("archived_at", System.currentTimeMillis());
        } else {
            values.putNull("archived_at");
        }
        db.update("progress_items", values, "id = ?", new String[]{String.valueOf(id)});
    }

    public void deleteItem(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete("progress_items", "id = ?", new String[]{String.valueOf(id)});
    }

    private ProgressItem readItem(Cursor cursor) {
        ProgressItem item = new ProgressItem();
        item.id = cursor.getLong(0);
        item.progressId = cursor.getLong(1);
        item.title = cursor.getString(2);
        item.memo = cursor.getString(3);
        item.deadlineMillis = getNullableLong(cursor, 4);
        item.createdAtMillis = cursor.getLong(5);
        item.archivedAtMillis = getNullableLong(cursor, 6);
        item.sortOrder = cursor.getInt(7);
        item.targetValue = cursor.isNull(8) ? null : cursor.getDouble(8);
        item.completedAtMillis = getNullableLong(cursor, 9);
        return item;
    }

    // ---------- 記録 ----------

    /**
     * HABITアイテムを「今日やった」として記録する。
     * すでに今日記録済みなら何もせず -1 を返す。記録できたら得た経験値を返す。
     */
    public int recordHabitDone(ProgressItem item, LocalDate date) {
        if (isHabitDoneOn(item.id, date)) {
            return -1;
        }
        long occurredAt = date.equals(LocalDate.now())
                ? System.currentTimeMillis()
                : date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        insertLog(item.progressId, item.id, LogType.HABIT_DONE, null,
                ExpRules.HABIT_DONE, occurredAt);
        return ExpRules.HABIT_DONE;
    }

    /** その日のHABIT記録を取り消す（ログを消す）。 */
    public void undoHabitDone(long itemId, LocalDate date) {
        long[] range = dayRangeMillis(date);
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete("activity_logs",
                "item_id = ? AND log_type = ? AND occurred_at >= ? AND occurred_at < ?",
                new String[]{String.valueOf(itemId), LogType.HABIT_DONE.name(),
                        String.valueOf(range[0]), String.valueOf(range[1])});
    }

    public boolean isHabitDoneOn(long itemId, LocalDate date) {
        long[] range = dayRangeMillis(date);
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM activity_logs"
                        + " WHERE item_id = ? AND log_type = ? AND occurred_at >= ? AND occurred_at < ?",
                new String[]{String.valueOf(itemId), LogType.HABIT_DONE.name(),
                        String.valueOf(range[0]), String.valueOf(range[1])})) {
            return cursor.moveToFirst() && cursor.getLong(0) > 0;
        }
    }

    /** そのアイテムを記録した日付の集合（連続記録の計算用）。 */
    public Set<LocalDate> getHabitDoneDates(long itemId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Set<LocalDate> result = new HashSet<>();
        try (Cursor cursor = db.rawQuery(
                "SELECT occurred_at FROM activity_logs WHERE item_id = ? AND log_type = ?",
                new String[]{String.valueOf(itemId), LogType.HABIT_DONE.name()})) {
            while (cursor.moveToNext()) {
                result.add(Instant.ofEpochMilli(cursor.getLong(0))
                        .atZone(ZoneId.systemDefault()).toLocalDate());
            }
        }
        return result;
    }

    /**
     * GOALアイテムを完了にする。得た経験値（全達成ボーナス含む）を返す。
     * すでに完了済みなら -1。
     */
    public int completeGoalItem(ProgressItem item) {
        if (item.isCompleted()) {
            return -1;
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            long now = System.currentTimeMillis();
            ContentValues values = new ContentValues();
            values.put("completed_at", now);
            db.update("goal_items", values, "id = ?", new String[]{String.valueOf(item.id)});
            insertLog(db, item.progressId, item.id, LogType.ITEM_COMPLETED, null,
                    ExpRules.ITEM_COMPLETED, now);
            int exp = ExpRules.ITEM_COMPLETED + maybeCategoryBonus(db, item.progressId, now);
            db.setTransactionSuccessful();
            return exp;
        } finally {
            db.endTransaction();
        }
    }

    /** GOALアイテムの完了を取り消す。完了ログも消すので経験値も戻る。 */
    public void uncompleteGoalItem(ProgressItem item) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.putNull("completed_at");
            db.update("goal_items", values, "id = ?", new String[]{String.valueOf(item.id)});
            db.delete("activity_logs", "item_id = ? AND log_type = ?",
                    new String[]{String.valueOf(item.id), LogType.ITEM_COMPLETED.name()});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * 数値型GOALアイテムに量を加算する。得た経験値を返す。
     * 目標に到達したら完了扱いになり、完了分と全達成ボーナスも加わる。
     */
    public int addGoalValue(ProgressItem item, double amount) {
        if (amount <= 0 || item.targetValue == null) {
            return 0;
        }
        double before = getNumericCurrentValue(item.id);
        int exp = ExpRules.forNumericProgress(amount, item.targetValue);
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            long now = System.currentTimeMillis();
            insertLog(db, item.progressId, item.id, LogType.VALUE_ADDED, amount, exp, now);
            if (!item.isCompleted() && before + amount >= item.targetValue) {
                ContentValues values = new ContentValues();
                values.put("completed_at", now);
                db.update("goal_items", values, "id = ?", new String[]{String.valueOf(item.id)});
                insertLog(db, item.progressId, item.id, LogType.ITEM_COMPLETED, null,
                        ExpRules.ITEM_COMPLETED, now);
                exp += ExpRules.ITEM_COMPLETED + maybeCategoryBonus(db, item.progressId, now);
            }
            db.setTransactionSuccessful();
            return exp;
        } finally {
            db.endTransaction();
        }
    }

    /**
     * 数値型GOALアイテムの直前の加算を取り消す（誤入力の訂正用）。
     * 取り消した量を返す。加算ログがなければ null。
     * 取り消しで目標を下回ったら、完了扱いと完了ログも戻す（経験値も戻る）。
     * カテゴリ全達成ボーナスは一度きりの仕様どおり戻さない。
     */
    public Double undoLastGoalValue(ProgressItem item) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            long logId = -1;
            double amount = 0.0;
            try (Cursor cursor = db.rawQuery(
                    "SELECT id, amount FROM activity_logs"
                            + " WHERE item_id = ? AND log_type = ?"
                            + " ORDER BY occurred_at DESC, id DESC LIMIT 1",
                    new String[]{String.valueOf(item.id), LogType.VALUE_ADDED.name()})) {
                if (cursor.moveToFirst()) {
                    logId = cursor.getLong(0);
                    amount = cursor.getDouble(1);
                }
            }
            if (logId < 0) {
                return null;
            }
            db.delete("activity_logs", "id = ?", new String[]{String.valueOf(logId)});
            if (item.isCompleted() && item.targetValue != null
                    && getNumericCurrentValue(item.id) < item.targetValue) {
                ContentValues values = new ContentValues();
                values.putNull("completed_at");
                db.update("goal_items", values, "id = ?",
                        new String[]{String.valueOf(item.id)});
                db.delete("activity_logs", "item_id = ? AND log_type = ?",
                        new String[]{String.valueOf(item.id),
                                LogType.ITEM_COMPLETED.name()});
            }
            db.setTransactionSuccessful();
            return amount;
        } finally {
            db.endTransaction();
        }
    }

    /** 数値型アイテムの現在値（加算ログの合計）。 */
    public double getNumericCurrentValue(long itemId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(amount), 0) FROM activity_logs"
                        + " WHERE item_id = ? AND log_type = ?",
                new String[]{String.valueOf(itemId), LogType.VALUE_ADDED.name()})) {
            return cursor.moveToFirst() ? cursor.getDouble(0) : 0.0;
        }
    }

    /**
     * カテゴリの全アイテムが完了していて、まだボーナスを出していなければ出す。
     * 一度出したボーナスは、完了を取り消して再度完了しても二重には出ない。
     */
    private int maybeCategoryBonus(SQLiteDatabase db, long progressId, long now) {
        try (Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM progress_items i"
                        + " LEFT JOIN goal_items gi ON gi.id = i.id"
                        + " WHERE i.progress_id = ? AND i.archived_at IS NULL"
                        + " AND gi.completed_at IS NULL",
                new String[]{String.valueOf(progressId)})) {
            if (!cursor.moveToFirst() || cursor.getLong(0) > 0) {
                return 0;
            }
        }
        try (Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM activity_logs WHERE progress_id = ? AND log_type = ?",
                new String[]{String.valueOf(progressId), LogType.CATEGORY_COMPLETED.name()})) {
            if (cursor.moveToFirst() && cursor.getLong(0) > 0) {
                return 0;
            }
        }
        insertLog(db, progressId, null, LogType.CATEGORY_COMPLETED, null,
                ExpRules.CATEGORY_COMPLETED, now);
        return ExpRules.CATEGORY_COMPLETED;
    }

    private void insertLog(long progressId, Long itemId, LogType type, Double amount,
                           int exp, long occurredAt) {
        insertLog(helper.getWritableDatabase(), progressId, itemId, type, amount, exp, occurredAt);
    }

    private void insertLog(SQLiteDatabase db, long progressId, Long itemId, LogType type,
                           Double amount, int exp, long occurredAt) {
        ContentValues values = new ContentValues();
        values.put("progress_id", progressId);
        putNullableLong(values, "item_id", itemId);
        values.put("log_type", type.name());
        putNullableDouble(values, "amount", amount);
        values.put("exp_gained", exp);
        values.put("occurred_at", occurredAt);
        values.put("note", "");
        db.insertOrThrow("activity_logs", null, values);
    }

    // ---------- 集計 ----------

    /** 累計経験値（全ログの合計）。 */
    public int getTotalExp() {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT COALESCE(SUM(exp_gained), 0) FROM activity_logs", null)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    /** 総記録回数。 */
    public int getTotalLogCount() {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM activity_logs", null)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    /** アイテムの記録履歴（新しい順）。 */
    public List<ActivityLog> getLogsForItem(long itemId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<ActivityLog> result = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(
                "SELECT id, progress_id, item_id, log_type, amount, exp_gained, occurred_at, note"
                        + " FROM activity_logs WHERE item_id = ? ORDER BY occurred_at DESC",
                new String[]{String.valueOf(itemId)})) {
            while (cursor.moveToNext()) {
                ActivityLog log = new ActivityLog();
                log.id = cursor.getLong(0);
                log.progressId = cursor.getLong(1);
                log.itemId = getNullableLong(cursor, 2);
                log.type = LogType.valueOf(cursor.getString(3));
                log.amount = cursor.isNull(4) ? null : cursor.getDouble(4);
                log.expGained = cursor.getInt(5);
                log.occurredAtMillis = cursor.getLong(6);
                log.note = cursor.getString(7);
                result.add(log);
            }
        }
        return result;
    }

    // ---------- サンプルデータ ----------

    /** カテゴリが1つもなければ、動作確認用のサンプルを入れる。 */
    public void seedSampleDataIfEmpty() {
        if (!getCategories(true).isEmpty()) {
            return;
        }
        ProgressCategory daily = new ProgressCategory();
        daily.kind = ProgressKind.HABIT;
        daily.title = "日課";
        daily.memo = "サンプルです。削除して構いません。";
        daily.scheduleType = ScheduleType.DAILY;
        long dailyId = insertCategory(daily);
        for (String name : new String[]{"ランニング", "勉強", "ダイエット"}) {
            ProgressItem item = new ProgressItem();
            item.progressId = dailyId;
            item.title = name;
            insertItem(item, ProgressKind.HABIT);
        }

        ProgressCategory travel = new ProgressCategory();
        travel.kind = ProgressKind.GOAL;
        travel.title = "旅行";
        travel.memo = "サンプルです。削除して構いません。";
        travel.measureType = MeasureType.COMPLETION;
        long travelId = insertCategory(travel);
        ProgressItem kyoto = null;
        for (String name : new String[]{"京都", "北海道", "沖縄"}) {
            ProgressItem item = new ProgressItem();
            item.progressId = travelId;
            item.title = name;
            long itemId = insertItem(item, ProgressKind.GOAL);
            if (name.equals("京都")) {
                kyoto = getItem(itemId);
            }
        }
        if (kyoto != null) {
            completeGoalItem(kyoto);
        }
    }

    // ---------- 小物 ----------

    private static long[] dayRangeMillis(LocalDate date) {
        ZoneId zone = ZoneId.systemDefault();
        long start = date.atStartOfDay(zone).toInstant().toEpochMilli();
        long end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
        return new long[]{start, end};
    }

    private static void putNullableLong(ContentValues values, String key, Long value) {
        if (value == null) {
            values.putNull(key);
        } else {
            values.put(key, value);
        }
    }

    private static void putNullableDouble(ContentValues values, String key, Double value) {
        if (value == null) {
            values.putNull(key);
        } else {
            values.put(key, value);
        }
    }

    private static Long getNullableLong(Cursor cursor, int index) {
        return cursor.isNull(index) ? null : cursor.getLong(index);
    }
}
