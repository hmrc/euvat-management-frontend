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

import controllers.actions.IdentifierAction
import controllers.routes
import models.ClientListDownloadResult
import play.api.Logging
import play.api.i18n.I18nSupport
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.EuVatRefundsService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.RetrievingClientView

import javax.inject.Inject
import scala.concurrent.ExecutionContext

class FindingClientListController @Inject()(
  val controllerComponents: MessagesControllerComponents,
  identify: IdentifierAction,
  service: EuVatRefundsService,
  view: RetrievingClientView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging:

  def onPageLoad(): Action[AnyContent] =
    identify { implicit request =>
      Ok(view()).withHeaders(
        "Refresh" -> s"0; url=${controllers.agents.routes.FindingClientListController.start().url}"
      )
    }

  def start(): Action[AnyContent] =
    identify.async { implicit request =>
      service
        .checkClientListDownload()
        .map {
          case ClientListDownloadResult.Succeeded =>
            Redirect(controllers.agents.routes.ManageEuvatClaimController.onPageLoad(request.identifierValue))

          case ClientListDownloadResult.Failed =>
            Redirect(routes.JourneyRecoveryController.onPageLoad())

          case ClientListDownloadResult.Pending =>
            Redirect(routes.JourneyRecoveryController.onPageLoad())

          case ClientListDownloadResult.SystemError =>
            Redirect(routes.JourneyRecoveryController.onPageLoad())
        }
        .recover { case ex =>
          logger.error("Client list download processing failed", ex)
          Redirect(routes.JourneyRecoveryController.onPageLoad())
        }
    }
