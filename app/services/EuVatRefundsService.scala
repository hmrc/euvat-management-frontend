/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package services

import config.FrontendAppConfig
import connectors.EuVatRefundsConnector
import models.{ClientListDownloadResult, ClientListStatus}
import models.responses.{ClientListDownloadStatusResponse, ProcessWaitTimes, LatestApplicationResponse}
import models.requests.LatestApplicationRequest
import org.apache.pekko.actor.ActorSystem
import org.apache.pekko.pattern.after
import play.api.Logging
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}
import scala.concurrent.duration.*
import ClientListStatus.{InProgress, InitiateDownload}
import ClientListDownloadResult.{Failed, Pending, Succeeded, SystemError}

@Singleton
class EuVatRefundsService @Inject() (
  connector: EuVatRefundsConnector,
  config: FrontendAppConfig,
  actorSystem: ActorSystem
                                    )(implicit ec: ExecutionContext)
  extends Logging:

  def getLatestApplications(latestApplicationRequest: LatestApplicationRequest)(implicit hc: HeaderCarrier): Future[LatestApplicationResponse] =
    connector.getLatestApplications(latestApplicationRequest)

  def getClientListDownloadStatus()(implicit hc: HeaderCarrier): Future[ClientListDownloadStatusResponse] =
    connector.getClientListDownloadStatus()

  def initiateClientDownload()(implicit hc: HeaderCarrier): Future[ProcessWaitTimes] =
    connector.initiateClientDownload()

  def checkClientListDownload()(implicit hc: HeaderCarrier): Future[ClientListDownloadResult] =
    getClientListDownloadStatus().flatMap { response =>
      response.status match {
        case InitiateDownload =>
          logger.info("Client list download status is 'initiateDownload'. Initiating client download.")
          initiateClientDownload().flatMap(pollClientList)

        case InProgress =>
          logger.info("Client list download status is 'inProgress'. Polling client list.")

          val waitTimes = ProcessWaitTimes(config.browserInvocationInterval, config.businessServiceIntervals)
          pollClientList(waitTimes)

        case ClientListStatus.Succeeded => Future.successful(Succeeded)

        case ClientListStatus.Failed    => Future.successful(Failed)
      }
    }

  private def pollClientList(waitTimes: ProcessWaitTimes)(implicit hc: HeaderCarrier): Future[ClientListDownloadResult] =
    if (
      waitTimes.browserInvocationInterval <= 0 ||
      waitTimes.businessServiceIntervals.isEmpty ||
      waitTimes.businessServiceIntervals.exists(_ <= 0)
    ) {
      logger.error("Invalid client list polling intervals")
      Future.successful(SystemError)
    } else {
      pollIntervals(waitTimes.businessServiceIntervals, waitTimes.browserInvocationInterval)
    }

  private def pollIntervals(
    intervals: List[Int],
    browserInterval: Int
  )(implicit hc: HeaderCarrier): Future[ClientListDownloadResult] =
    intervals match {
      case interval :: remaining =>
        after(interval.millis, actorSystem.scheduler)(getClientListDownloadStatus()).flatMap { response =>
          response.status match {
            case ClientListStatus.Succeeded => Future.successful(Succeeded)
            case ClientListStatus.Failed    => Future.successful(Failed)

            case InProgress | InitiateDownload =>
              if (remaining.nonEmpty) pollIntervals(remaining, browserInterval)
              else handleExhaustedPolling(response.status, browserInterval)
          }
        }

      case Nil =>
        logger.error("No client list polling intervals configured")
        Future.successful(SystemError)
    }

  private def handleExhaustedPolling(
    lastStatus: ClientListStatus,
    browserInterval: Int
  )(implicit hc: HeaderCarrier): Future[ClientListDownloadResult] =
    lastStatus match {
      case InitiateDownload =>
        logger.error(
          "Client list download status after wait is 'initiateDownload'. Please increase the service wait time intervals."
        )
        Future.successful(SystemError)

      case InProgress =>
        after(browserInterval.millis, actorSystem.scheduler)(getClientListDownloadStatus()).map { response =>
          response.status match {
            case ClientListStatus.Succeeded => Succeeded
            case ClientListStatus.Failed    => Failed
            case InProgress                 => Pending

            case InitiateDownload =>
              logger.error("Client list download status after final wait is 'initiateDownload'.")
              SystemError
          }
        }

      case ClientListStatus.Succeeded => Future.successful(Succeeded)
      case ClientListStatus.Failed    => Future.successful(Failed)
    }
