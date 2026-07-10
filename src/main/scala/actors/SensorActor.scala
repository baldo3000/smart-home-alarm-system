package com.baldo3000.shas
package actors

import HomeAlarmProtocol.SensorTriggered

import org.apache.pekko.actor.typed.scaladsl.{ActorContext, Behaviors}
import org.apache.pekko.actor.typed.{ActorRef, Behavior}

object SensorActor:
  enum Command:
    case Arm(triggerTo: ActorRef[SensorTriggered])
    case Disarm, Trigger

  export Command.*

  def apply(sensorID: String): Behavior[Command] = Behaviors.setup: context =>
    disarmed(context, sensorID)

  private def disarmed(context: ActorContext[Command], sensorID: String): Behavior[Command] =
    Behaviors.receiveMessagePartial:
      case Arm(triggerTo) =>
        context.log.info(s"Sensor $sensorID armed")
        armed(context, sensorID, triggerTo)

      case Trigger =>
        context.log.info(s"Sensor $sensorID triggered while disarmed")
        Behaviors.same

  private def armed(context: ActorContext[Command], sensorID: String, triggerTo: ActorRef[SensorTriggered]): Behavior[Command] =
    Behaviors.receiveMessagePartial:
      case Disarm =>
        context.log.info(s"Sensor $sensorID disarmed")
        disarmed(context, sensorID)

      case Trigger =>
        context.log.info(s"Sensor $sensorID triggered while armed")
        triggerTo ! SensorTriggered(sensorID)
        Behaviors.same
