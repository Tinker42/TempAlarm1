# TempAlarm1
An app that enables users to have alarms to go off at set temperatures

Android app that allows a user to schedule alarms to specific temperatures by their ZIP Code or GPS location.
It would notify a user when temperatures fall below or exceed their specified temperatures by regularly comparing them to retrieved temps for their ZIP Code or GPS Location.
This helps protect against unnoticed changes in temperatures to prevent hypothermia, heat stroke, and energy inefficient household drafts.
The user can also set active times for the app stay alert and inactive times for the app to not disturb the user.
I hope to add warnings for emergencies and a Celsius option.

TODO:
 - Implement / update alarm code. (currently commented out)
   - Issue: while in weather worker, unable to access the list of alarms
     - cannot check existing "mainViewModel" object
     - checking database seems to not work either...
   - Need to research about how database access works.
 - app not able to send the alarm when app is closed/not-open (may not be an issue anymore, need to test)
   - This is because the alarm logic is inside MainActivity.java on line 240.
   - Logic should be inside the WeatherWorker.java on line 236 so that it runs without reliance on app being open.
 - Fix Log.e calls to be accurately logged as info, warning or actual error.
