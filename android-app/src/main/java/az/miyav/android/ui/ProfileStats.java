package az.miyav.android.ui;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import az.miyav.android.R;
import az.miyav.domain.walk.MemberStats;

/** Shows a star average and a completed-walk count only when the database returned those figures. */
final class ProfileStats {
    private ProfileStats() {
    }

    static void bind(Context context, View row, TextView rating, TextView jobs, MemberStats stats) {
        boolean showRating = stats != null && stats.showRating();
        boolean showJobs = stats != null && stats.showCompleted();
        rating.setVisibility(showRating ? View.VISIBLE : View.GONE);
        jobs.setVisibility(showJobs ? View.VISIBLE : View.GONE);
        row.setVisibility(showRating || showJobs ? View.VISIBLE : View.GONE);
        if (showRating) {
            rating.setText(context.getString(R.string.profile_stat_stars, Labels.rating(stats.average().orElseThrow())));
        }
        if (showJobs) {
            jobs.setText(context.getString(R.string.profile_stat_completed_count, stats.completed()));
        }
    }
}
