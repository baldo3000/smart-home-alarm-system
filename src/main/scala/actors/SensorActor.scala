package com.baldo3000.shas
package actors

import HomeAlarmProtocol.SensorTriggered

import org.apache.pekko.actor.typed.scaladsl.{ActorContext, Behaviors}
import org.apache.pekko.actor.typed.{ActorRef, Behavior}

object SensorActor:
  enum Command:
    case Trigger

  export Command.*

  def apply(
      sensorID: String,
      triggerTo: ActorRef[SensorTriggered]
  ): Behavior[Command] = Behaviors.setup: context =>
    active(context, sensorID, triggerTo)

  private def active(
      context: ActorContext[Command],
      sensorID: String,
      triggerTo: ActorRef[SensorTriggered]
  ): Behavior[Command] =
    Behaviors.receiveMessage:
      case Trigger =>
        context.log.info(s"Sensor $sensorID triggered")
        triggerTo ! SensorTriggered(sensorID)
        Behaviors.same
