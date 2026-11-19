#Class name :cust.app.workorder.CloseOldCompWOCron
#This is a hand-written reference conversion of a custom cron task class (it was not generated).
#The required parameters to create this in Maximo Environment are as follows:
#OBJECTNAME: (none - cron task launch point)
#ATTRIBUTENAME: (none - cron task launch point)
#LAUNCHPOINT: CRONTASK
#EVENTTYPE: (none) - create a cron task instance of the standard script cron task
#(class com.ibm.tivoli.maximo.script.ScriptCrontask), set its SCRIPTNAME parameter
#to this script and its SCRIPTARG parameter to the number of days (for example 30).
#The DAYS parameter of the Java class becomes SCRIPTARG, read through the implicit variable arg.
from java.util import Calendar
from psdi.mbo import SqlFormat
from psdi.server import MXServer
from psdi.util import MXException
from psdi.util.logging import MXLoggerFactory

logger = MXLoggerFactory.getLogger("maximo.cust.closeoldcomp")

# cronAction() becomes the main script body. getRunasUserInfo() becomes the
# implicit variable runAsUserInfo and getParamAsInt("DAYS") becomes int(arg).
days = 30
if arg:
    days = int(arg)

mx_server = MXServer.getMXServer()
cal = Calendar.getInstance()
cal.setTime(mx_server.getDate())
cal.add(Calendar.DAY_OF_MONTH, -days)

wo_set = mx_server.getMboSet("WORKORDER", runAsUserInfo)
try:
    sqf = SqlFormat(runAsUserInfo, "status = 'COMP' and statusdate < :1")
    sqf.setDate(1, cal.getTime())
    wo_set.setWhere(sqf.format())

    closed = 0
    wo = wo_set.moveFirst()
    while wo is not None:
        try:
            wo.changeStatus("CLOSE", mx_server.getDate(), "Closed by cron task after %d days in COMP" % days)
            closed += 1
        except MXException as e:
            # One bad record must not stop the whole batch
            logger.warn("Could not close work order %s: %s" % (wo.getString("WONUM"), e.getMessage()))
        wo = wo_set.moveNext()
    wo_set.save()
    logger.info("Closed %d work orders" % closed)
finally:
    # Cron scripts open their own MboSets, so they must close them
    wo_set.close()
