/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_9.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.constants.ObjectActionConstants;
import com.liferay.object.model.ObjectAction;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jan Brychta
 */
@RunWith(Arquillian.class)
public class CMSObjectEntrySubscriptionUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_objectDefinitions = new ArrayList<>();

		for (String externalReferenceCode : _EXTERNAL_REFERENCE_CODES) {
			ObjectDefinition objectDefinition =
				_objectDefinitionLocalService.
					fetchObjectDefinitionByExternalReferenceCode(
						externalReferenceCode, TestPropsValues.getCompanyId());

			Assert.assertNotNull(objectDefinition);

			if (objectDefinition.isEnableObjectEntrySubscription()) {
				objectDefinition.setEnableObjectEntrySubscription(false);

				objectDefinition =
					_objectDefinitionLocalService.updateObjectDefinition(
						objectDefinition);
			}

			for (String name :
					ObjectActionConstants.getSubscriptionObjectActionNames()) {

				ObjectAction objectAction =
					_objectActionLocalService.fetchObjectAction(
						objectDefinition.getObjectDefinitionId(), name);

				if (objectAction == null) {
					continue;
				}

				_objectActionLocalService.deleteObjectAction(objectAction);
			}

			_objectDefinitions.add(objectDefinition);
		}
	}

	@Test
	public void testUpgradeEnablesSubscriptionObjectActions() throws Exception {
		_runUpgrade();

		_assertSubscriptionObjectActionsActive();

		_runUpgrade();

		_assertSubscriptionObjectActionsActive();
	}

	private void _assertSubscriptionObjectActionsActive() throws Exception {
		for (ObjectDefinition objectDefinition : _objectDefinitions) {
			ObjectDefinition updatedObjectDefinition =
				_objectDefinitionLocalService.
					fetchObjectDefinitionByExternalReferenceCode(
						objectDefinition.getExternalReferenceCode(),
						objectDefinition.getCompanyId());

			Assert.assertTrue(
				updatedObjectDefinition.isEnableObjectEntrySubscription());

			for (String name :
					ObjectActionConstants.getSubscriptionObjectActionNames()) {

				ObjectAction objectAction =
					_objectActionLocalService.fetchObjectAction(
						updatedObjectDefinition.getObjectDefinitionId(), name);

				Assert.assertNotNull(objectAction);
				Assert.assertTrue(objectAction.isActive());
			}
		}
	}

	private void _runUpgrade() throws Exception {
		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator, _CLASS_NAME);

		upgradeProcess.upgrade();
	}

	private static final String _CLASS_NAME =
		"com.liferay.site.cms.site.initializer.internal.upgrade.v3_0_9." +
			"CMSObjectEntrySubscriptionUpgradeProcess";

	private static final String[] _EXTERNAL_REFERENCE_CODES = {
		"L_CMS_BASIC_DOCUMENT", "L_CMS_BASIC_WEB_CONTENT", "L_CMS_BLOG",
		"L_CMS_EXTERNAL_VIDEO"
	};

	@Inject
	private ObjectActionLocalService _objectActionLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	private List<ObjectDefinition> _objectDefinitions;

	@Inject(
		filter = "component.name=com.liferay.site.cms.site.initializer.internal.upgrade.registry.SiteCMSSiteInitializerUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}