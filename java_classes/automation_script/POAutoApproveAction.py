#Class name :cust.app.po.POAutoApproveAction
#This is a hand-written reference conversion of a custom action class (it was not generated).
#The required parameters to create this in Maximo Environment are as follows:
#OBJECTNAME: PO
#ATTRIBUTENAME: (none - action launch point)
#LAUNCHPOINT: ACTION
#EVENTTYPE: (none) - the launch point creates an action with the launch point name.
#Point the workflow node (or escalation) at that action instead of the old
#CUSTOM CLASS action, then delete the old action.
from psdi.mbo import SqlFormat
from psdi.server import MXServer

APPROVAL_THRESHOLD = 5000.0

# applyCustomAction(mbo, params) becomes the main script body. The record the
# action runs on is available as the implicit variable mbo.
mx_server = MXServer.getMXServer()

# Compare the internal status value so status synonyms also match
status = mx_server.getMaximoDD().getTranslator().toInternalString("POSTATUS", mbo.getString("STATUS"))

if status == "WAPPR" and not mbo.isNull("VENDOR") and mbo.getDouble("TOTALCOST") <= APPROVAL_THRESHOLD:
    # :vendor and :orgid are bound from the PO's own attributes
    sqf = SqlFormat(mbo, "company = :vendor and orgid = :orgid")
    company_set = mx_server.getMboSet("COMPANIES", mbo.getUserInfo())
    try:
        company_set.setWhere(sqf.format())
        company = company_set.moveFirst()
        if company is not None and not company.getBoolean("DISABLED"):
            mbo.changeStatus("APPR", mx_server.getDate(), "Auto-approved by workflow action")
    finally:
        # Always close MboSets that the script opens itself
        company_set.close()
