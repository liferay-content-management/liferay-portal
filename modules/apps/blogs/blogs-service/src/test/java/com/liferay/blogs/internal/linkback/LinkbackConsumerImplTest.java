/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.blogs.internal.linkback;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.comment.CommentManager;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.InetAddressUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.net.InetAddress;

import org.junit.After;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author David Reyes
 */
public class LinkbackConsumerImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_linkbackConsumerImpl, "_commentManager", _commentManager);
		ReflectionTestUtil.setFieldValue(_linkbackConsumerImpl, "_http", _http);

		_inetAddressUtilMockedStatic.when(
			() -> InetAddressUtil.getInetAddressByName(_LOCAL_HOST)
		).thenReturn(
			_localInetAddress
		);

		_inetAddressUtilMockedStatic.when(
			() -> InetAddressUtil.isLocalInetAddress(_localInetAddress)
		).thenReturn(
			true
		);
	}

	@After
	public void tearDown() {
		_inetAddressUtilMockedStatic.close();
	}

	@Test
	public void testVerifyTrackback() throws Exception {
		String url = "http://" + _REMOTE_HOST;

		Mockito.when(
			_http.URLtoString(_matchOptions(url))
		).thenReturn(
			StringBundler.concat(
				"<a href=\"", _ENTRY_URL, "\">", RandomTestUtil.randomString(),
				"</a>")
		);

		_linkbackConsumerImpl.verifyTrackback(_COMMENT_ID, url, _ENTRY_URL);

		Mockito.verifyNoInteractions(_commentManager);
	}

	@Test
	public void testVerifyTrackbackWhenSourceLacksEntryURL() throws Exception {
		String url = "https://" + _REMOTE_HOST;

		Mockito.when(
			_http.URLtoString(_matchOptions(url))
		).thenReturn(
			RandomTestUtil.randomString()
		);

		_linkbackConsumerImpl.verifyTrackback(_COMMENT_ID, url, _ENTRY_URL);

		Mockito.verify(
			_commentManager
		).deleteComment(
			_COMMENT_ID
		);
	}

	@Test
	public void testVerifyTrackbackWhenURLIsNotAllowed() throws Exception {

		// Local host

		_linkbackConsumerImpl.verifyTrackback(
			_COMMENT_ID, "http://" + _LOCAL_HOST, _ENTRY_URL);

		// Malformed URL

		_linkbackConsumerImpl.verifyTrackback(
			_COMMENT_ID, RandomTestUtil.randomString(), _ENTRY_URL);

		// Unsupported protocol

		_linkbackConsumerImpl.verifyTrackback(
			_COMMENT_ID, "ftp://" + _REMOTE_HOST, _ENTRY_URL);

		Mockito.verify(
			_commentManager, Mockito.times(3)
		).deleteComment(
			_COMMENT_ID
		);

		Mockito.verifyNoInteractions(_http);
	}

	private Http.Options _matchOptions(String location) {
		return Mockito.argThat(
			options ->
				(options != null) && !options.isFollowRedirects() &&
				location.equals(options.getLocation()));
	}

	private static final long _COMMENT_ID = RandomTestUtil.randomLong();

	private static final String _ENTRY_URL =
		"http://" + RandomTestUtil.randomString();

	private static final String _LOCAL_HOST = RandomTestUtil.randomString();

	private static final String _REMOTE_HOST = RandomTestUtil.randomString();

	private final CommentManager _commentManager = Mockito.mock(
		CommentManager.class);
	private final Http _http = Mockito.mock(Http.class);
	private final MockedStatic<InetAddressUtil> _inetAddressUtilMockedStatic =
		Mockito.mockStatic(InetAddressUtil.class);
	private final LinkbackConsumerImpl _linkbackConsumerImpl =
		new LinkbackConsumerImpl();
	private final InetAddress _localInetAddress = Mockito.mock(
		InetAddress.class);

}