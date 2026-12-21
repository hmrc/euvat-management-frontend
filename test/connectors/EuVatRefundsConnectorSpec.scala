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

package connectors

import base.SpecBase
import com.sun.net.httpserver.HttpServer
import models.responses.{AgentClient, AgentClientList, ProcessWaitTimes}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{verify, when}
import org.scalatestplus.mockito.MockitoSugar
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.libs.json.Json
import play.api.test.Helpers.running
import uk.gov.hmrc.http.client.{HttpClientV2, RequestBuilder}
import uk.gov.hmrc.http.{Authorization, HeaderCarrier, StringContextOps, UpstreamErrorResponse}
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicReference
import scala.concurrent.{ExecutionContext, Future}

class EuVatRefundsConnectorSpec extends SpecBase with MockitoSugar {

  implicit private val ec: ExecutionContext = ExecutionContext.global
  implicit private val hc: HeaderCarrier = HeaderCarrier()

  "initiateClientDownload" - {
    "must call the backend with the supplied header carrier and return the response" in {
      val http = mock[HttpClientV2]
      val builder = mock[RequestBuilder]
      val config = mock[ServicesConfig]
      val expected = ProcessWaitTimes(1000, List(1000, 5000))
      when(config.baseUrl("euvat-refunds")).thenReturn("http://localhost:18502")
      when(http.get(any())(any())).thenReturn(builder)
      when(builder.execute[ProcessWaitTimes](any(), any())).thenReturn(Future.successful(expected))

      val connector = new EuVatRefundsConnector(config, http)
      connector.initiateClientDownload().futureValue mustEqual expected
      verify(http).get(url"http://localhost:18502/euvat-refunds/agents/client-download")(hc)
    }

    "must propagate backend failures" in {
      val http = mock[HttpClientV2]
      val builder = mock[RequestBuilder]
      val config = mock[ServicesConfig]
      val failure = UpstreamErrorResponse("Forbidden", 403)
      when(config.baseUrl("euvat-refunds")).thenReturn("http://localhost:18502")
      when(http.get(any())(any())).thenReturn(builder)
      when(builder.execute[ProcessWaitTimes](any(), any())).thenReturn(Future.failed(failure))

      val connector = new EuVatRefundsConnector(config, http)
      connector.initiateClientDownload().failed.futureValue mustEqual failure
    }
  }

  "getAgentClientList" - {
    "must use the default pagination values and return the response" in {
      val http = mock[HttpClientV2]
      val builder = mock[RequestBuilder]
      val config = mock[ServicesConfig]
      val expected = AgentClientList(List(AgentClient(Some("Name"), "123456789", Some("ref"))), 1)
      when(config.baseUrl("euvat-refunds")).thenReturn("http://localhost:18502")
      when(http.get(any())(any())).thenReturn(builder)
      when(builder.execute[AgentClientList](any(), any())).thenReturn(Future.successful(expected))

      val connector = new EuVatRefundsConnector(config, http)
      connector.getAgentClientList().futureValue mustEqual expected
      verify(http).get(url"http://localhost:18502/euvat-refunds/agents/client-list?start=0&count=10")(hc)
    }

    "must forward the requested pagination values and propagate backend failures" in {
      val http = mock[HttpClientV2]
      val builder = mock[RequestBuilder]
      val config = mock[ServicesConfig]
      val failure = UpstreamErrorResponse("Forbidden", 403)
      when(config.baseUrl("euvat-refunds")).thenReturn("http://localhost:18502")
      when(http.get(any())(any())).thenReturn(builder)
      when(builder.execute[AgentClientList](any(), any())).thenReturn(Future.failed(failure))

      val connector = new EuVatRefundsConnector(config, http)
      connector.getAgentClientList(start = 20, count = 5).failed.futureValue mustEqual failure
      verify(http).get(url"http://localhost:18502/euvat-refunds/agents/client-list?start=20&count=5")(hc)
    }
  }

  "AgentClientList" - {
    "must read optional client fields and retain totalCount for empty pages" in {
      Json
        .parse(
          """{"clients":[{"vatRegistrationNumber":"001234567"}],"totalCount":1}"""
        )
        .as[AgentClientList] mustEqual AgentClientList(List(AgentClient(None, "001234567", None)), 1)

      Json.parse("""{"clients":[],"totalCount":3}""").as[AgentClientList] mustEqual AgentClientList(Nil, 3)
    }

    "must reject an invalid backend response" in {
      Json.parse("""{"clients":[]}""").validate[AgentClientList].isError mustBe true
    }
  }

  "ProcessWaitTimes" - {
    "must read the backend response" in {
      Json
        .parse("""{"browserInvocationInterval":2500,"businessServiceIntervals":[1000,5000]}""")
        .as[ProcessWaitTimes] mustEqual ProcessWaitTimes(2500, List(1000, 5000))
    }

    "must reject an invalid backend response" in {
      Json.parse("""{"browserInvocationInterval":1000}""").validate[ProcessWaitTimes].isError mustBe true
    }
  }

  "the HTTP connector" - {
    "must send authentication and decode responses, failing on backend errors and invalid JSON" in {
      val server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0)
      val response = new AtomicReference((200, """{"browserInvocationInterval":2500,"businessServiceIntervals":[1000,5000]}"""))
      val receivedAuth = new AtomicReference[String]()
      val receivedMethod = new AtomicReference[String]()
      val receivedPath = new AtomicReference[String]()
      server.createContext(
        "/euvat-refunds/agents/client-download",
        exchange => {
          receivedAuth.set(exchange.getRequestHeaders.getFirst("Authorization"))
          receivedMethod.set(exchange.getRequestMethod)
          receivedPath.set(exchange.getRequestURI.toString)
          val (status, body) = response.get()
          val bytes = body.getBytes(StandardCharsets.UTF_8)
          exchange.getResponseHeaders.add("Content-Type", "application/json")
          exchange.sendResponseHeaders(status, bytes.length.toLong)
          val stream = exchange.getResponseBody
          try stream.write(bytes)
          finally stream.close()
        }
      )
      server.start()
      try {
        val app = new GuiceApplicationBuilder()
          .configure(
            "microservice.services.euvat-refunds.host" -> "localhost",
            "microservice.services.euvat-refunds.port" -> server.getAddress.getPort
          )
          .build()
        running(app) {
          val connector = app.injector.instanceOf[EuVatRefundsConnector]
          val authenticated = HeaderCarrier(authorization = Some(Authorization("Bearer test-token")))
          connector.initiateClientDownload()(authenticated).futureValue mustEqual ProcessWaitTimes(2500, List(1000, 5000))
          receivedMethod.get() mustEqual "GET"
          receivedPath.get() mustEqual "/euvat-refunds/agents/client-download"
          receivedAuth.get() mustEqual "Bearer test-token"

          response.set((403, """{"error":"forbidden"}"""))
          connector.initiateClientDownload()(authenticated).failed.futureValue match {
            case error: UpstreamErrorResponse => error.statusCode mustEqual 403
            case other                        => fail(s"Expected an upstream error, got $other")
          }

          response.set((200, """{"browserInvocationInterval":1000}"""))
          connector.initiateClientDownload()(authenticated).failed.futureValue mustBe a[Exception]
        }
      } finally {
        server.stop(0)
      }
    }
  }
}
