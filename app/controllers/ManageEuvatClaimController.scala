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

package controllers

import config.FrontendAppConfig
import controllers.actions.*
import models.UserAnswers
import models.requests.LatestApplicationRequest
import play.api.Logging

import javax.inject.Inject
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import services.EuVatRefundsService
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.ManageEuvatClaimView

import scala.concurrent.ExecutionContext

class ManageEuvatClaimController @Inject() (
  override val messagesApi: MessagesApi,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  appConfig: FrontendAppConfig,
  sessionRepository: SessionRepository,
  val controllerComponents: MessagesControllerComponents,
  service: EuVatRefundsService,
  view: ManageEuvatClaimView
)(using ExecutionContext)
    extends FrontendBaseController
    with I18nSupport
    with Logging {

  def onPageLoad: Action[AnyContent] = (identify andThen getData).async { implicit request =>
    service
      .getLatestApplications(buildAppRequest(request.userId))
      .map { latestResp =>
//        if (latestResp.totalApplication > 0) {
//          logger.warn("You cannot have more than one draft claim for each EU member state")
//          Future.successful(Redirect(controllers.routes.JourneyRecoveryController.onPageLoad()))
//        } else {
        Ok(view(appConfig.makeClaimUrl, latestResp.applications))
//        }
      }
  }

  private def buildAppRequest(userId: String): LatestApplicationRequest = {
    LatestApplicationRequest(
      applicantVatRegNumber = userId,
      refundingCountry      = None,
      startDate             = None,
      endDate               = None,
      representativeId      = None, // For agent - agent vrn
      orderBy               = None,
      sortOrder             = None,
      startAt               = None,
      maxNumber             = 100
    )
  }

}
