package com.baldo3000.shas
package actors

import HomeAlarmProtocol.*

import org.apache.pekko.actor.typed.scaladsl.{ActorContext, Behaviors}
import org.apache.pekko.actor.typed.{ActorRef, Behavior}

import scala.concurrent.duration.{DurationInt, FiniteDuration}

object HomeAlarmGuardian:

  enum Command:
    case WrappedSensorTriggered(result: SensorTriggered)
    case WrappedPINEntered(result: PINEntered)
    case SimulateSensorTriggered(sensorID: String)
    case SimulatePINEntered(pin: Int, armConfig: ArmConfig)
    case Arm, StartAlarm

  export Command.*

  private enum TimerKey:
    case ExitDelay, Alarm

  val exitDelayDuration: FiniteDuration = 3.seconds
  val entryDelayDuration: FiniteDuration = 5.seconds

  /** Immutable parts of the actor's running state. */
  private final case class State(
      correctPIN: Int,
      keypad: ActorRef[KeypadActor.Command],
      sensors: Map[SensorConfig, ActorRef[SensorActor.Command]],
      siren: ActorRef[SirenActor.Command]
  )

  def apply(
      correctPin: Int,
      sensorsConfigs: Seq[SensorConfig]
  ): Behavior[Command] =
    Behaviors.setup: context =>
      val pinEnteredAdapter =
        context.messageAdapter[PINEntered](WrappedPINEntered.apply)
      val sensorTriggeredAdapter =
        context.messageAdapter[SensorTriggered](WrappedSensorTriggered.apply)
      val keypad = context.spawn(KeypadActor(pinEnteredAdapter), "Keypad")
      val sensors = sensorsConfigs
        .map: conf =>
          conf -> context.spawn(
            SensorActor(conf.sensorID, sensorTriggeredAdapter),
            s"Sensor-${conf.sensorID}"
          )
        .toMap
      val siren = context.spawn(SirenActor(), "Siren")
      disarmed(State(correctPin, keypad, sensors, siren), context)

  private def disarmed(
      state: State,
      context: ActorContext[Command]
  ): Behavior[Command] =
    Behaviors.receiveMessagePartial:
      withSimulation(state):
        case WrappedPINEntered(PINEntered(pin, armConfig)) =>
          onCorrectPIN(state, context, pin, "arming the system"):
            Behaviors.withTimers: timer =>
              timer.cancelAll()
              timer.startSingleTimer(TimerKey.ExitDelay, Arm, exitDelayDuration)
              exitDelay(state, context, armConfig)

  private def exitDelay(
      state: State,
      context: ActorContext[Command],
      armConfig: ArmConfig
  ): Behavior[Command] =
    Behaviors.receiveMessagePartial:
      withSimulation(state):
        case WrappedPINEntered(PINEntered(pin, _)) =>
          onCorrectPIN(state, context, pin, "exiting exit delay"):
            disarmed(state, context)
        case Arm =>
          context.log.info("System armed")
          armed(state, context, armConfig)

  private def armed(
      state: State,
      context: ActorContext[Command],
      armConfig: ArmConfig
  ): Behavior[Command] =
    Behaviors.receiveMessagePartial:
      withSimulation(state):
        case WrappedPINEntered(PINEntered(pin, _)) =>
          onCorrectPIN(state, context, pin, "disarming the system"):
            disarmed(state, context)
        case WrappedSensorTriggered(SensorTriggered(sensorId)) =>
          if shouldTriggerAlarm(armConfig, sensorId, state.sensors) then
            context.log.info("Active sensor triggered, starting alarm")
            Behaviors.withTimers: timer =>
              timer.cancelAll()
              timer.startSingleTimer(
                TimerKey.Alarm,
                StartAlarm,
                entryDelayDuration
              )
              entryDelay(state, context)
          else
            context.log.info("Inactive sensor triggered, not starting alarm")
            Behaviors.same

  private def entryDelay(
      state: State,
      context: ActorContext[Command]
  ): Behavior[Command] =
    Behaviors.receiveMessagePartial:
      withSimulation(state):
        case WrappedPINEntered(PINEntered(pin, _)) =>
          onCorrectPIN(state, context, pin, "exiting entry delay"):
            disarmed(state, context)
        case StartAlarm =>
          context.log.info("System alarm starting")
          state.siren ! SirenActor.Start
          alarm(state, context)

  private def alarm(
      state: State,
      context: ActorContext[Command]
  ): Behavior[Command] =
    Behaviors.receiveMessagePartial:
      withSimulation(state):
        case WrappedPINEntered(PINEntered(pin, _)) =>
          onCorrectPIN(state, context, pin, "disabling alarm"):
            state.siren ! SirenActor.Stop
            disarmed(state, context)

  private def withSimulation(
      state: State
  )(
      rest: PartialFunction[Command, Behavior[Command]]
  ): PartialFunction[Command, Behavior[Command]] =
    rest.orElse(simulationCommands(state))

  private inline def onCorrectPIN(
      state: State,
      context: ActorContext[Command],
      pin: Int,
      action: String
  )(transition: => Behavior[Command]): Behavior[Command] =
    if pin == state.correctPIN then
      context.log.info(s"PIN entered correctly, $action")
      transition
    else
      context.log.info(s"PIN entered incorrectly, not $action")
      Behaviors.same

  private def simulationCommands(
      state: State
  ): PartialFunction[Command, Behavior[Command]] =
    case SimulatePINEntered(pin, armConfig) =>
      state.keypad ! KeypadActor.EnterPIN(pin, armConfig)
      Behaviors.same
    case SimulateSensorTriggered(sensorId) =>
      state.sensors
        .find((conf, _) => conf.sensorID == sensorId)
        .foreach((_, sensor) => sensor ! SensorActor.Trigger)
      Behaviors.same

  private def shouldTriggerAlarm(
      armConfig: ArmConfig,
      sensorId: String,
      sensors: Map[SensorConfig, ActorRef[SensorActor.Command]]
  ): Boolean = armConfig match
    case ArmConfig.Full          => true
    case ArmConfig.Partial(zone) =>
      sensors.contains(SensorConfig(sensorId, zone))
    case ArmConfig.None => false
