package com.baldo3000.shas
package actors

import HomeAlarmProtocol.{ArmConfig, PINEntered}

import org.apache.pekko.actor.typed.scaladsl.Behaviors
import org.apache.pekko.actor.typed.{ActorRef, Behavior}

object KeypadActor:
  enum Command:
    case EnterPIN(pin: Int, armConfig: ArmConfig)

  export Command.*

  def apply(sendPinTo: ActorRef[PINEntered]): Behavior[Command] =
    active(sendPinTo)

  private def active(sendPinTo: ActorRef[PINEntered]): Behavior[Command] =
    Behaviors.receive: (context, message) =>
      message match
        case EnterPIN(pin, armConfig) =>
          context.log.info(s"Entered PIN: $pin")
          sendPinTo ! PINEntered(pin, armConfig)
          Behaviors.same
