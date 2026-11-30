/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.fragment.renderer;

import com.liferay.info.constants.InfoDisplayWebKeys;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.site.cms.site.initializer.internal.util.ObjectEntryFolderUtil;

import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Jürgen Kappler
 */
public class EditFolderComponentSectionFragmentRendererTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		MockitoAnnotations.openMocks(this);

		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(_portal);
	}

	@Test
	public void testGetProps() throws Exception {
		_testGetPropsMergesSubscriptionProps();
		_testGetPropsWithoutObjectEntryFolder();
	}

	private void _testGetPropsMergesSubscriptionProps() throws Exception {
		ObjectEntryFolder objectEntryFolder = Mockito.mock(
			ObjectEntryFolder.class);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			InfoDisplayWebKeys.INFO_ITEM, objectEntryFolder);

		Map<String, Object> subscriptionProps =
			HashMapBuilder.<String, Object>put(
				"hasSubscribePermission", RandomTestUtil.randomBoolean()
			).put(
				"isSubscribed", RandomTestUtil.randomBoolean()
			).put(
				"subscribedToParentFolder", RandomTestUtil.randomBoolean()
			).put(
				"subscribeURL", RandomTestUtil.randomString()
			).build();

		try (MockedStatic<ObjectEntryFolderUtil>
				objectEntryFolderUtilMockedStatic = Mockito.mockStatic(
					ObjectEntryFolderUtil.class)) {

			objectEntryFolderUtilMockedStatic.when(
				() -> ObjectEntryFolderUtil.getSubscriptionProps(
					mockHttpServletRequest, objectEntryFolder)
			).thenReturn(
				subscriptionProps
			);

			Map<String, Object> props =
				_editFolderComponentSectionFragmentRenderer.getProps(
					null, mockHttpServletRequest);

			Assert.assertEquals(
				subscriptionProps.get("hasSubscribePermission"),
				props.get("hasSubscribePermission"));
			Assert.assertEquals(
				subscriptionProps.get("isSubscribed"),
				props.get("isSubscribed"));
			Assert.assertEquals(
				subscriptionProps.get("subscribedToParentFolder"),
				props.get("subscribedToParentFolder"));
			Assert.assertEquals(
				subscriptionProps.get("subscribeURL"),
				props.get("subscribeURL"));
		}
	}

	private void _testGetPropsWithoutObjectEntryFolder() throws Exception {
		String redirect = "javascript:alert(1)";

		String escapedRedirect = RandomTestUtil.randomString();

		Mockito.when(
			_portal.escapeRedirect(redirect)
		).thenReturn(
			escapedRedirect
		);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameter("redirect", redirect);

		Map<String, Object> props =
			_editFolderComponentSectionFragmentRenderer.getProps(
				null, mockHttpServletRequest);

		Assert.assertEquals(escapedRedirect, props.get("backURL"));
		Assert.assertEquals(Boolean.FALSE, props.get("hasSubscribePermission"));
		Assert.assertEquals(Boolean.FALSE, props.get("isSubscribed"));
		Assert.assertEquals(
			Boolean.FALSE, props.get("subscribedToParentFolder"));
		Assert.assertNull(props.get("subscribeURL"));
	}

	private final EditFolderComponentSectionFragmentRenderer
		_editFolderComponentSectionFragmentRenderer =
			new EditFolderComponentSectionFragmentRenderer();

	@Mock
	private Portal _portal;

}