package cust.app.workorder;

import java.util.Calendar;

import psdi.app.system.CrontaskParamInfo;
import psdi.app.workorder.WORemote;
import psdi.mbo.MboRemote;
import psdi.mbo.MboSetRemote;
import psdi.mbo.SqlFormat;
import psdi.server.MXServer;
import psdi.server.SimpleCronTask;
import psdi.util.MXException;
import psdi.util.logging.MXLogger;
import psdi.util.logging.MXLoggerFactory;

/* Reference example: custom cron task class (not a field class).
 * Registered in the Cron Task Setup application. Closes work orders that
 * have been in COMP status for more than DAYS days.
 *
 * Equivalent automation script: CRONTASK launch point. The script runs
 * through the standard ScriptCrontask class; the DAYS parameter becomes
 * the cron task instance's SCRIPTARG parameter.
 */
public class CloseOldCompWOCron extends SimpleCronTask {

    private static final MXLogger LOGGER = MXLoggerFactory.getLogger("maximo.cust.closeoldcomp");

    @Override
    public CrontaskParamInfo[] getParameters() throws MXException {
        CrontaskParamInfo days = new CrontaskParamInfo();
        days.setName("DAYS");
        days.setDefault("30");
        return new CrontaskParamInfo[] { days };
    }

    @Override
    public void cronAction() {
        MboSetRemote woSet = null;
        try {
            MXServer mxServer = MXServer.getMXServer();
            int days = getParamAsInt("DAYS");

            Calendar cal = Calendar.getInstance();
            cal.setTime(mxServer.getDate());
            cal.add(Calendar.DAY_OF_MONTH, -days);

            woSet = mxServer.getMboSet("WORKORDER", getRunasUserInfo());
            SqlFormat sqf = new SqlFormat(getRunasUserInfo(), "status = 'COMP' and statusdate < :1");
            sqf.setDate(1, cal.getTime());
            woSet.setWhere(sqf.format());

            int closed = 0;
            MboRemote wo = woSet.moveFirst();
            while (wo != null) {
                try {
                    ((WORemote) wo).changeStatus("CLOSE", mxServer.getDate(),
                            "Closed by cron task after " + days + " days in COMP");
                    closed++;
                } catch (MXException e) {
                    // One bad record must not stop the whole batch
                    LOGGER.warn("Could not close work order " + wo.getString("WONUM") + ": " + e.getMessage());
                }
                wo = woSet.moveNext();
            }
            woSet.save();
            LOGGER.info("Closed " + closed + " work orders");
        } catch (Exception e) {
            LOGGER.error("CloseOldCompWOCron failed", e);
        } finally {
            try {
                if (woSet != null) {
                    woSet.close();
                }
            } catch (Exception e) {
                // ignore
            }
        }
    }
}
