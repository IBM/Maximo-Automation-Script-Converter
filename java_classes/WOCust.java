package cust.app.workorder;

import java.rmi.RemoteException;
import java.util.Calendar;

import psdi.app.workorder.WO;
import psdi.mbo.MboSet;
import psdi.server.MXServer;
import psdi.util.MXApplicationException;
import psdi.util.MXException;

/* Reference example: custom Mbo class (not a field class).
 * This class extends the WORKORDER Mbo and is registered through a
 * companion custom WOSet class in Database Configuration (not shown).
 * It overrides save() to enforce emergency work order rules.
 *
 * Equivalent automation script: OBJECT launch point on WORKORDER,
 * event SAVE, Before Save, on Add and Update.
 */
public class WOCust extends WO {

    public WOCust(MboSet ms) throws MXException, RemoteException {
        super(ms);
    }

    @Override
    public void save() throws MXException, RemoteException {
        if (!toBeDeleted() && "EM".equalsIgnoreCase(getString("WORKTYPE"))) {

            // Emergency work must say where the work happens
            if (isNull("ASSETNUM") && isNull("LOCATION")) {
                throw new MXApplicationException("custerrgrp", "emneedsassetorloc");
            }

            // Emergency work is always priority 1
            if (isNull("WOPRIORITY") || getInt("WOPRIORITY") != 1) {
                setValue("WOPRIORITY", 1, NOACCESSCHECK);
            }

            // New emergency work orders get a target start of now + 4 hours
            if (toBeAdded() && isNull("TARGSTARTDATE")) {
                Calendar cal = Calendar.getInstance();
                cal.setTime(MXServer.getMXServer().getDate());
                cal.add(Calendar.HOUR_OF_DAY, 4);
                setValue("TARGSTARTDATE", cal.getTime(), NOACCESSCHECK);
            }
        }
        super.save();
    }
}
