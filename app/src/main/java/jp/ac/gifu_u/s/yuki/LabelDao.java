package jp.ac.gifu_u.s.yuki;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import io.reactivex.Completable;
import io.reactivex.Single;

import java.util.List;

// Labelテーブルに対する処理を記述
@Dao
public interface LabelDao {
    @Query("SELECT * FROM label")
    Single<List<LabelEntity>> getAll();  // 全てのラベルを取得

    @Query("SELECT * FROM label WHERE id = :labelID")
    Single<LabelEntity> findByID(int labelID);  // IDからレコードを取得

    @Query("SELECT * FROM label WHERE id IN (:labelIDs)")
    Single<List<LabelEntity>> findAllByID(int[] labelIDs);  // IDからレコードを取得(複数)

    @Query("SELECT * FROM label WHERE label = :label")
    Single<LabelEntity> findByLabel(String label);  // ラベルからレコードを取得

    @Query("SELECT * FROM label WHERE label IN (:labels)")
    Single<List<LabelEntity>> findAllByID(String[] labels);  // ラベルからレコードを取得(複数)

    @Insert
    Completable insertAll(LabelEntity... labels);  // 挿入

    @Update
    Completable update(LabelEntity... labels);  // idが一致するデータを置換

    @Delete
    Completable delete(LabelEntity label);  // 削除
}
