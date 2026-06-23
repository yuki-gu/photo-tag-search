package jp.ac.gifu_u.s.yuki;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import io.reactivex.Completable;
import io.reactivex.Single;

// ImageFileテーブルに対する処理
@Dao
public interface ImageFileDao {
    @Query("SELECT * FROM image_file")
    Single<List<ImageFileEntity>> getAll();  // 全て取得

    @Query("SELECT * FROM image_file WHERE uri = :uri LIMIT 1")
    Single<ImageFileEntity> findByUri(String uri);  // Uriからレコードを取得


    @Insert
    Completable insertAll(ImageFileEntity... images);  // 挿入

    @Update
    Completable update(ImageFileEntity... images);  // idが一致するデータを置換

    @Delete
    Completable delete(ImageFileEntity image);  // 削除

    @Query("DELETE FROM image_file")
    Completable deleteAll();  // 全てのデータを削除
}
