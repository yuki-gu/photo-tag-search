package jp.ac.gifu_u.s.yuki;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

// 補完方法を変更したAutoCompleteTextView
public class CustomAutoCompleteTextView extends androidx.appcompat.widget.AppCompatAutoCompleteTextView {
    public CustomAutoCompleteTextView(@NonNull Context context) {
        super(context);
    }

    public CustomAutoCompleteTextView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public CustomAutoCompleteTextView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void replaceText(CharSequence text) {
        // ()の中身は補完しないように
        super.replaceText(text.toString().replaceAll("\\s*\\(.*\\)|\\s*（.*）", ""));
    }
}
