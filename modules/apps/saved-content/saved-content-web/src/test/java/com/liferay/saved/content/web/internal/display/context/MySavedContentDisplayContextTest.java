/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.saved.content.web.internal.display.context;

import com.liferay.asset.kernel.model.AssetRenderer;
import com.liferay.info.exception.InfoItemPermissionException;
import com.liferay.info.item.InfoItemReference;
import com.liferay.info.item.InfoItemServiceRegistryUtil;
import com.liferay.info.item.provider.InfoItemPermissionProvider;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.portlet.LiferayPortletRequest;
import com.liferay.portal.kernel.portlet.LiferayPortletResponse;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.portlet.PortletRequest;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Brian Wulbern
 */
public class MySavedContentDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		PortalUtil portalUtil = new PortalUtil();

		Portal portal = Mockito.mock(Portal.class);

		HttpServletRequest httpServletRequest = Mockito.mock(
			HttpServletRequest.class);

		Mockito.when(
			httpServletRequest.getAttribute(WebKeys.THEME_DISPLAY)
		).thenReturn(
			_themeDisplay
		);

		Mockito.when(
			portal.getHttpServletRequest(Mockito.any(PortletRequest.class))
		).thenReturn(
			httpServletRequest
		);

		portalUtil.setPortal(portal);

		Mockito.when(
			_themeDisplay.getPermissionChecker()
		).thenReturn(
			_permissionChecker
		);

		_mySavedContentDisplayContext = new MySavedContentDisplayContext(
			Mockito.mock(LiferayPortletRequest.class),
			Mockito.mock(LiferayPortletResponse.class));
	}

	@After
	public void tearDown() {
		_infoItemServiceRegistryUtilMockedStatic.close();
	}

	@Test
	public void testGetAssetTitle() throws Exception {
		AssetRenderer<?> assetRenderer = _getAssetRenderer(true);

		String title = RandomTestUtil.randomString();

		Mockito.when(
			assetRenderer.getTitle(Mockito.any())
		).thenReturn(
			title
		);

		Assert.assertEquals(
			title, _mySavedContentDisplayContext.getAssetTitle(assetRenderer));

		Assert.assertEquals(
			StringPool.BLANK,
			_mySavedContentDisplayContext.getAssetTitle(
				_getAssetRenderer(false)));
	}

	@Test
	public void testIsStatusExpiredOrInTrash() throws Exception {
		AssetRenderer<?> assetRenderer = _getAssetRenderer(false);

		Assert.assertFalse(
			_mySavedContentDisplayContext.isStatusExpiredOrInTrash(
				assetRenderer));

		Mockito.when(
			assetRenderer.getStatus()
		).thenReturn(
			WorkflowConstants.STATUS_EXPIRED
		);

		Assert.assertTrue(
			_mySavedContentDisplayContext.isStatusExpiredOrInTrash(
				assetRenderer));
	}

	@Test
	public void testIsVisible() throws Exception {
		Assert.assertFalse(
			_mySavedContentDisplayContext.isVisible(_getAssetRenderer(false)));
		Assert.assertTrue(
			_mySavedContentDisplayContext.isVisible(_getAssetRenderer(true)));

		InfoItemPermissionProvider<?> infoItemPermissionProvider = Mockito.mock(
			InfoItemPermissionProvider.class);

		Mockito.when(
			infoItemPermissionProvider.hasPermission(
				Mockito.eq(_permissionChecker),
				Mockito.any(InfoItemReference.class),
				Mockito.eq(ActionKeys.VIEW))
		).thenReturn(
			true
		);

		_infoItemServiceRegistryUtilMockedStatic.when(
			() -> InfoItemServiceRegistryUtil.getFirstInfoItemService(
				InfoItemPermissionProvider.class, null)
		).thenReturn(
			infoItemPermissionProvider
		);

		Assert.assertTrue(
			_mySavedContentDisplayContext.isVisible(_getAssetRenderer(false)));

		Mockito.when(
			infoItemPermissionProvider.hasPermission(
				Mockito.eq(_permissionChecker),
				Mockito.any(InfoItemReference.class),
				Mockito.eq(ActionKeys.VIEW))
		).thenThrow(
			InfoItemPermissionException.class
		);

		Assert.assertFalse(
			_mySavedContentDisplayContext.isVisible(_getAssetRenderer(false)));
	}

	private AssetRenderer<?> _getAssetRenderer(boolean viewPermission)
		throws Exception {

		AssetRenderer<?> assetRenderer = Mockito.mock(AssetRenderer.class);

		Mockito.when(
			assetRenderer.getStatus()
		).thenReturn(
			WorkflowConstants.STATUS_APPROVED
		);

		Mockito.when(
			assetRenderer.hasViewPermission(_permissionChecker)
		).thenReturn(
			viewPermission
		);

		return assetRenderer;
	}

	private final MockedStatic<InfoItemServiceRegistryUtil>
		_infoItemServiceRegistryUtilMockedStatic = Mockito.mockStatic(
			InfoItemServiceRegistryUtil.class);
	private MySavedContentDisplayContext _mySavedContentDisplayContext;
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);
	private final ThemeDisplay _themeDisplay = Mockito.mock(ThemeDisplay.class);

}