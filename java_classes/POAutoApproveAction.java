package cust.app.po;

import java.rmi.RemoteException;

import psdi.app.po.PORemote;
import psdi.common.action.ActionCustomClass;
import psdi.mbo.MboRemote;
import psdi.mbo.MboSetRemote;
import psdi.mbo.SqlFormat;
import psdi.server.MXServer;
import psdi.util.MXException;

/* Reference example: custom action class (not a field class).
 * Registered in the Actions application as type CUSTOM CLASS and called
 * from a node in a PO approval workflow (or from an escalation).
 * Auto-approves a PO that is waiting for approval when its total cost is
 * within the threshold and its vendor is not disabled.
 *
 * Equivalent automation script: ACTION launch point on PO. The action
 * created by the launch point replaces the CUSTOM CLASS action.
 */
public class POAutoApproveAction implements ActionCustomClass {

    private static final double APPROVAL_THRESHOLD = 5000.0;

    public POAutoApproveAction() {
        super();
    }

    public void applyCustomAction(MboRemote mbo, Object[] params) throws MXException, RemoteException {
        MXServer mxServer = MXServer.getMXServer();

        // Compare the internal status value so status synonyms also match
        String status = mxServer.getMaximoDD().getTranslator()
                .toInternalString("POSTATUS", mbo.getString("STATUS"));
        if (!"WAPPR".equals(status)) {
            return;
        }
        if (mbo.isNull("VENDOR") || mbo.getDouble("TOTALCOST") > APPROVAL_THRESHOLD) {
            return;
        }

        // :vendor and :orgid are bound from the PO's own attributes
        SqlFormat sqf = new SqlFormat(mbo, "company = :vendor and orgid = :orgid");
        MboSetRemote companySet = mxServer.getMboSet("COMPANIES", mbo.getUserInfo());
        try {
            companySet.setWhere(sqf.format());
            MboRemote company = companySet.moveFirst();
            if (company != null && !company.getBoolean("DISABLED")) {
                ((PORemote) mbo).changeStatus("APPR", mxServer.getDate(),
                        "Auto-approved by workflow action");
            }
        } finally {
            companySet.close();
        }
    }
}
