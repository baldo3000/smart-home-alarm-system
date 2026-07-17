package com.baldo3000.shas

object HomeAlarmProtocol:
  type Zone = String
  
  enum ArmConfig:
    case None, Full
    case Partial(zone: Zone)

  case class SensorConfig(sensorID: String, zone: Zone)

  case class SensorTriggered(sensorID: String)

  case class PINEntered(pin: Int, armConfig: ArmConfig)

  
