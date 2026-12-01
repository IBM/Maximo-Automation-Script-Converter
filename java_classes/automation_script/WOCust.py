#Class name :cust.app.workorder.WOCust
#This is a hand-written reference conversion of a custom Mbo class (it was not generated).
#The required parameters to create this in Maximo Environment are as follows:
#OBJECTNAME: WORKORDER
#ATTRIBUTENAME: (none - object launch point)
#LAUNCHPOINT: OBJECT
#EVENTTYPE: SAVE - Before Save, on Add and Update (not Delete)
#After the script is active, set the class of WORKORDER back to the standard
#psdi.app.workorder.WOSet in Database Configuration and remove the custom classes.
from java.util import Calendar
from psdi.mbo import MboConstants
from psdi.server import MXServer

# Java save() runs once per Mbo before it is written. An OBJECT launch point with
# the Before Save event does the same, so the save() override body becomes the
# main script body and super.save() is not needed.
# toBeDeleted() is not needed either because the launch point is not bound to Delete.
if mbo.getString("WORKTYPE").upper() == "EM":

    # Emergency work must say where the work happens
    if mbo.isNull("ASSETNUM") and mbo.isNull("LOCATION"):
        service.error("custerrgrp", "emneedsassetorloc")

    # Emergency work is always priority 1
    if mbo.isNull("WOPRIORITY") or mbo.getInt("WOPRIORITY") != 1:
        mbo.setValue("WOPRIORITY", 1, MboConstants.NOACCESSCHECK)

    # New emergency work orders get a target start of now + 4 hours
    if mbo.toBeAdded() and mbo.isNull("TARGSTARTDATE"):
        cal = Calendar.getInstance()
        cal.setTime(MXServer.getMXServer().getDate())
        cal.add(Calendar.HOUR_OF_DAY, 4)
        mbo.setValue("TARGSTARTDATE", cal.getTime(), MboConstants.NOACCESSCHECK)
