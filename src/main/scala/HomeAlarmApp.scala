package com.baldo3000.shas

import HomeAlarmProtocol.{ArmConfig, SensorConfig}
import actors.HomeAlarmGuardian
import actors.HomeAlarmGuardian.Command.*

import org.apache.pekko.actor.typed.ActorSystem

@main
def main(): Unit =
  val sensors = Seq(
    SensorConfig("sensor1", "perimeter"),
    SensorConfig("sensor2", "bedrooms")
  )
  val system =
    ActorSystem(HomeAlarmGuardian(1234, sensors), "HomeAlarm")
  system ! SimulatePINEntered(1235, ArmConfig.None)
  system ! SimulatePINEntered(1234, ArmConfig.Partial("perimeter"))
  Thread.sleep(5000)
  system ! SimulateSensorTriggered("sensor1")
  Thread.sleep(1000)
  system ! SimulatePINEntered(1235, ArmConfig.None)

  Thread.sleep(4000)
  system ! SimulateSensorTriggered("sensor2")
  Thread.sleep(1000)
  system ! SimulateSensorTriggered("sensor1")
  system ! SimulatePINEntered(1235, ArmConfig.None)
  Thread.sleep(10000)
  system ! SimulatePINEntered(1234, ArmConfig.None)

  Thread.sleep(1000)
  system.close()
