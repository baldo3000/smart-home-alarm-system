package com.baldo3000.shas

object HomeAlarmProtocol:
  case class SensorTriggered(sensorID: String)

  case class PINEntered(pin: Int)
