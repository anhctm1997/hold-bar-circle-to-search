package vn.local.cuchi;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * Starts the bar again after a reboot or a kill. OriginOS does not always deliver BOOT_COMPLETED to this app,
 * but persisted jobs are run by the system itself.
 */
public class KeepAliveJob extends JobService {
    private static final int PERIODIC = 1;

    static void schedule(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        if (js.getPendingJob(PERIODIC) != null) return;
        js.schedule(new JobInfo.Builder(PERIODIC, new ComponentName(c, KeepAliveJob.class))
                .setPeriodic(15 * 60 * 1000L).setPersisted(true).build());
    }

    @Override public boolean onStartJob(JobParameters p) {
        Log.i("CuChi", "job " + p.getJobId());
        try {
            startForegroundService(new Intent(this, BarService.class));
        } catch (IllegalStateException e) {
            Log.w("CuChi", "start refused: " + e.getMessage());
        }
        return false;
    }

    @Override public boolean onStopJob(JobParameters p) { return false; }
}
