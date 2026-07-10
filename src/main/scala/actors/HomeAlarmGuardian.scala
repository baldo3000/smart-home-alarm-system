package com.baldo3000.shas
package actors

import HomeAlarmProtocol.{PINEntered, SensorTriggered}

object HomeAlarmGuardian:
  enum Command:
    case WrappedSensorTriggered(result: SensorTriggered)
    case WrappedPINEntered(result: PINEntered)

    export Command.*
    
  