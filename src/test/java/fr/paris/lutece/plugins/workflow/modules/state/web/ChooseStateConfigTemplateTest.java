/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.workflow.modules.state.web;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.workflow.modules.state.service.IChooseStateController;
import fr.paris.lutece.plugins.workflowcore.service.task.ITask;
import fr.paris.lutece.portal.service.template.AppTemplateService;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.util.ReferenceList;

/**
 * Rendering of the configuration form of the choose state task: the label and the help of each controller are translated
 */
public class ChooseStateConfigTemplateTest extends LuteceTestCase
{
    private static final String TEMPLATE = "admin/plugins/workflow/modules/state/task_choose_state_config_form.html";
    private static final String KEY_LABEL = "module.workflow.state.chooseStateActionDaemon.name";
    private static final String KEY_HELP = "module.workflow.state.changeStateDaemon.description";
    private static final String FRENCH_HELP = "Ex\u00e9cute les taches du workflow de changement d'\u00e9tat";

    // keys whose texts appear nowhere else in the template, so that the assertions only hold if the help and the label of the controller are translated
    private static final class TestController implements IChooseStateController
    {
        @Override
        public String getLabelKey( )
        {
            return KEY_LABEL;
        }

        @Override
        public String getHelpKey( )
        {
            return KEY_HELP;
        }

        @Override
        public String getName( )
        {
            return "testController";
        }

        @Override
        public boolean control( ITask task, int nIdResource, String strResourceType )
        {
            return true;
        }
    }

    @Test
    public void testControllerLabelAndHelpAreTranslated( )
    {
        Map<String, Object> model = new HashMap<>( );
        model.put( "list_states", new ReferenceList( ) );
        model.put( "controller_list", List.of( new TestController( ) ) );

        String strEnglish = AppTemplateService.getTemplate( TEMPLATE, Locale.ENGLISH, model ).getHtml( );
        assertTrue( strEnglish.contains( "Executes tasks of the state change workflow" ), strEnglish );
        assertTrue( strEnglish.contains( "Choose next state daemon" ), strEnglish );

        String strFrench = AppTemplateService.getTemplate( TEMPLATE, Locale.FRENCH, model ).getHtml( );
        assertTrue( strFrench.contains( FRENCH_HELP ), strFrench );

        for ( String strHtml : new String [ ] {
                strEnglish, strFrench
        } )
        {
            assertFalse( strHtml.contains( KEY_HELP ), strHtml );
            assertFalse( strHtml.contains( "getHelpKey" ), strHtml );
            assertFalse( strHtml.contains( "${" ), strHtml );
            assertFalse( strHtml.contains( "#i18n{" ), strHtml );
        }
    }
}
