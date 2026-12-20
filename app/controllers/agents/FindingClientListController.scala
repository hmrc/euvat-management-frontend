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

package controllers.agents

import config.FrontendAppConfig
import controllers.actions.IdentifierAction
import models.ClientListDownloadResult
import play.api.Logging
import play.api.i18n.I18nSupport
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents, Request, Result}
import services.{ClientListPollingResult, ClientListPollingService, EuVatRefundsService}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.RetrievingClientView

import javax.inject.Inject
import scala.concurrent.ExecutionContext
import scala.util.control.NonFatal

class FindingClientListController @Inject()(
                                             val controllerComponents: MessagesControllerComponents,
                                             identify: IdentifierAction,
                                             service: EuVatRefundsService,
                                             pollingService: ClientListPollingService,
                                             appConfig: FrontendAppConfig,
                                             view: RetrievingClientView
                                           )(implicit ec: ExecutionContext)
  extends FrontendBaseController
    with I18nSupport
    with Logging:

  def onPageLoad(): Action[AnyContent] =
    identify { implicit request =>
      Ok(view()).withHeaders(
        "Refresh" -> s"0; url=${routes.FindingClientListController.start().url}"
      )
    }

  def start(): Action[AnyContent] =
    identify.async { implicit request =>
      service
        .checkClientListDownload()
        .map {
          case ClientListDownloadResult.Succeeded =>
            Redirect(routes.ManageEuvatClaimController.onPageLoad(request.identifierValue))

          case ClientListDownloadResult.Pending =>
            waitingPage(nextAttempt = 1)

          case ClientListDownloadResult.Failed | ClientListDownloadResult.SystemError =>
            Redirect(routes.ClientListNotFoundController.onPageLoad())
        }
        .recover { case ex =>
          logger.error("Client list download processing failed", ex)
          Redirect(routes.ClientListNotFoundController.onPageLoad())
        }
    }

  def poll(attempt: Int): Action[AnyContent] =
    identify.async { implicit request =>
      pollingService
        .checkStatus(attempt)
        .map {
          case ClientListPollingResult.Succeeded =>
            Redirect(routes.ManageEuvatClaimController.onPageLoad(request.identifierValue))

          case ClientListPollingResult.CheckAgain(nextAttempt) =>
            waitingPage(nextAttempt)
        }
        .recover { case NonFatal(ex) =>
          logger.error(s"Client list download browser polling stopped on attempt $attempt", ex)
          Redirect(routes.ClientListNotFoundController.onPageLoad())
        }
    }

  private def waitingPage(nextAttempt: Int)(implicit request: Request[?]): Result =
    Ok(view()).withHeaders(
      "Refresh" -> s"${appConfig.browserPollingIntervalSeconds}; url=${routes.FindingClientListController.poll(nextAttempt).url}"
    )