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

import base.SpecBase
import config.FrontendAppConfig
import models.{ClaimWithActions, TraderPrivileges}
import models.responses.LatestApplication
import org.mockito.Mockito.when
import org.scalatest.LoneElement

import java.time.{Clock, Instant, LocalDateTime, ZoneId}

class ClaimActionServiceGuardSpec extends SpecBase with LoneElement {

  private val config = mock[FrontendAppConfig]
  private val fixedClock = Clock.fixed(Instant.now(), ZoneId.of("UTC"))
  private val viewClaimUrl = "http:localhost:123/view-claim-url/1"
  private val amendClaimUrl = "http:localhost:123/amend-claim-url"
  private val updateClaimUrl = "http:localhost:123/update-claim-url"
  private val updateAmendClaimUrl = "http:localhost:123/update-amend-claim-url"
  private val deleteClaimUrl = "http:localhost:123/delete-claim-url"

  private val underTest = new ClaimActionServiceGuard(config, fixedClock)

  private val traderPrivileges = TraderPrivileges(
    isExemptGBTrader = true,
    isGBTraderWhoCanAmend = true,
    showCreateNew = true,
    isSingleMarketTrader = true
  )

  private val application = LatestApplication(
    applicationId = 1L,
    refundingCountryCode = "GB",
    periodStartDate = LocalDateTime.now(fixedClock),
    periodEndDate = LocalDateTime.now(),
    applicationNumber = "123",
    applicationStatus = Some("D"),
    submissionStatus = None,
    applicationVersion = LocalDateTime.now(fixedClock)
  )

  when(config.viewClaimUrlFor(application.applicationId)).thenReturn(viewClaimUrl)
  when(config.updateClaimUrl).thenReturn(updateClaimUrl)
  when(config.amendClaimUrl).thenReturn(amendClaimUrl)
  when(config.updateAmendClaimUrl).thenReturn(updateAmendClaimUrl)
  when(config.deleteClaimUrl).thenReturn(deleteClaimUrl)

  "must show [View, Delete]" - {
    "for Unsubmitted claim (i.e application status is D and there is no submission status)" in {
      val result = underTest.resolveActions(List(application), traderPrivileges)

      result.loneElement.application mustEqual application
      result.loneElement.actions mustEqual("View", "Delete")
      result.loneElement.actionLinks mustEqual(updateClaimUrl, deleteClaimUrl)
    }
  }

  "must show [Edit (View), Delete]" - {
    "for Amend in progress (i.e application status is A and there is no submission status)" in {
      val inProgressApplication = application.copy(applicationStatus = Some("A"))
      val result = underTest.resolveActions(List(inProgressApplication), traderPrivileges)

      result.loneElement.application mustEqual inProgressApplication
      result.loneElement.actions mustEqual("View", "Delete")
      result.loneElement.actionLinks mustEqual(updateAmendClaimUrl, deleteClaimUrl)
    }
  }

  "must show [Edit (View), Amend]" - {
    "for Submitted claim (submissionStatus is S)" - {
      "when refund start date is within last 2 years and isSingleMarketTrader = false" in {
        val submittedApplication = application.copy(
          periodStartDate = LocalDateTime.now(fixedClock).minusYears(2).plusNanos(1),
          submissionStatus = Some("S")
        )

        val privileges = traderPrivileges.copy(isSingleMarketTrader = false)

        val result = underTest.resolveActions(List(submittedApplication), privileges)

        result.loneElement.application mustEqual submittedApplication
        result.loneElement.actions mustEqual("View", "Amend")
        result.loneElement.actionLinks mustEqual(viewClaimUrl, amendClaimUrl)
      }

      "when refund start date is within last 2 years and isExemptGBTrader = false" in {
        val submittedApplication = application.copy(
          periodStartDate = LocalDateTime.now(fixedClock).minusYears(2).plusNanos(1),
          submissionStatus = Some("S")
        )

        val privileges = traderPrivileges.copy(
          isExemptGBTrader = false,
          isGBTraderWhoCanAmend = true,
          showCreateNew = true,
          isSingleMarketTrader = true
        )

        val result = underTest.resolveActions(List(submittedApplication), privileges)

        result.loneElement.application mustEqual submittedApplication
        result.loneElement.actions mustEqual("View", "Amend")
        result.loneElement.actionLinks mustEqual(viewClaimUrl, amendClaimUrl)
      }
    }
  }

  "must show [Edit (View)]" - {
    "for Submitted claim (submissionStatus is S)" - {
      "when refund start date is 2 or more years old and isSingleMarketTrader = true" in {
        val expiredSubmittedApplication = application.copy(
          periodStartDate = LocalDateTime.now(fixedClock).minusYears(2),
          submissionStatus = Some("S")
        )

        val privileges = traderPrivileges.copy(
          isExemptGBTrader = false,
          isGBTraderWhoCanAmend = false,
          showCreateNew = false,
          isSingleMarketTrader = true
        )

        val result = underTest.resolveActions(List(expiredSubmittedApplication), privileges)

        result.loneElement.application mustEqual expiredSubmittedApplication
        result.loneElement.actions mustEqual("View", "")
        result.loneElement.actionLinks mustEqual(viewClaimUrl, "")
      }

      "when refund start date is 2 or more years old and isExemptGBTrader = true" in {
        val expiredSubmittedApplication = application.copy(
          periodStartDate = LocalDateTime.now(fixedClock).minusYears(2),
          submissionStatus = Some("S")
        )

        val privileges = traderPrivileges.copy(
          isExemptGBTrader = true,
          isGBTraderWhoCanAmend = false,
          showCreateNew = false,
          isSingleMarketTrader = false
        )

        val result = underTest.resolveActions(List(expiredSubmittedApplication), privileges)

        result.loneElement.application mustEqual expiredSubmittedApplication
        result.loneElement.actions mustEqual("View", "")
        result.loneElement.actionLinks mustEqual(viewClaimUrl, "")
      }

      "when there is an existing amend in progress" in {
        val submittedApplication = application.copy(submissionStatus = Some("S"))
        val amendInProgressApplication = submittedApplication.copy(applicationStatus = Some("A"))

        val privileges = traderPrivileges.copy(
          isExemptGBTrader = false,
          isGBTraderWhoCanAmend = false,
          showCreateNew = false,
          isSingleMarketTrader = false
        )

        val result = underTest.resolveActions(List(submittedApplication, amendInProgressApplication), privileges)

        result mustEqual List(
          ClaimWithActions(submittedApplication, ("View", ""), (viewClaimUrl, "")),
          ClaimWithActions(amendInProgressApplication, ("View", ""), (updateAmendClaimUrl, ""))
        )
      }
    }

    "for unsubmitted claim" - {
      "must show [View]" - {
        "when isGBTraderWhoCanAmend = true" in {
          val unsubmittedApplication = application.copy(
            submissionStatus = None,
            applicationStatus = None
          )

          val privileges = traderPrivileges.copy(
            isExemptGBTrader = false,
            isGBTraderWhoCanAmend = true,
            showCreateNew = false,
            isSingleMarketTrader = false
          )

          val result = underTest.resolveActions(List(unsubmittedApplication), privileges)

          result.loneElement.application mustEqual unsubmittedApplication
          result.loneElement.actions mustEqual("View", "")
          result.loneElement.actionLinks mustEqual(updateClaimUrl, "")
        }

        "when showCreateNew = true" in {
          val unsubmittedApplication = application.copy(
            submissionStatus = None,
            applicationStatus = None
          )

          val privileges = traderPrivileges.copy(
            isExemptGBTrader = false,
            isGBTraderWhoCanAmend = false,
            showCreateNew = true,
            isSingleMarketTrader = false
          )

          val result = underTest.resolveActions(List(unsubmittedApplication), privileges)

          result.loneElement.application mustEqual unsubmittedApplication
          result.loneElement.actions mustEqual("View", "")
          result.loneElement.actionLinks mustEqual(updateClaimUrl, "")
        }
      }

      "must show []" - {
        "when all tracer privileges are false" in {
          val unsubmittedApplication = application.copy(
            submissionStatus = None,
            applicationStatus = None
          )

          val privileges = traderPrivileges.copy(
            isExemptGBTrader = false,
            isGBTraderWhoCanAmend = false,
            showCreateNew = false,
            isSingleMarketTrader = false
          )

          val result = underTest.resolveActions(List(unsubmittedApplication), privileges)

          result.loneElement.application mustEqual unsubmittedApplication
          result.loneElement.actions mustEqual("", "")
          result.loneElement.actionLinks mustEqual("", "")
        }
      }
    }
  }

}