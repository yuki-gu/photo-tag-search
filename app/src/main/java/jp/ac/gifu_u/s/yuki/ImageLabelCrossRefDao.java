package jp.ac.gifu_u.s.yuki;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import io.reactivex.Completable;
import io.reactivex.Single;

// ImageLabelCrossRefテーブルに対する処理を記述
@Dao
public interface ImageLabelCrossRefDao {
    // labelsに含まれるラベルを1つでも持つ画像を取得
    @Query("SELECT image_file.* FROM image_file " +
            "INNER JOIN images_labels ON images_labels.image_id = image_file.id " +
            "INNER JOIN label ON label.id = images_labels.label_id " +
            "WHERE label.label IN (:labels)"
    )
    Single<List<ImageFileEntity>> getImagesFromLabel(List<String> labels);

    @Insert
    Completable insertAll(ImageLabelCrossRef... refs);  // 挿入

    @Query("DELETE FROM images_labels")
    Completable deleteAll();  // 全てのデータを削除
}
