/*
 * Copyright (c) 2002-2022, City of Paris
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
package fr.paris.lutece.plugins.workflow.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.commons.beanutils.BeanUtils;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.workflow.modules.duration.business.PrerequisiteDurationConfig;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import fr.paris.lutece.util.bean.BeanUtil;
import jakarta.servlet.http.HttpServletRequest;

/**
 * The configuration of a prerequisite is populated without its identifier: an indexed, mapped or nested form of idPrerequisite gave an
 * internal error (HTTP 500) when the configuration was saved
 */
public class RequestWithoutPropertyTest
{
    private static final String PROPERTY = "idPrerequisite";

    @Test
    public void testIndexedFormsOfTheIdentifierAreRemoved( ) throws Exception
    {
        MockHttpServletRequest request = newRequest( );
        PrerequisiteDurationConfig config = new PrerequisiteDurationConfig( );
        config.setIdPrerequisite( 7 );

        HttpServletRequest filtered = RequestWithoutProperty.of( request, PROPERTY );
        BeanUtils.populate( config, BeanUtil.convertMap( filtered.getParameterMap( ) ) );

        assertEquals( 7, config.getIdPrerequisite( ) );
        assertEquals( 30, config.getDuration( ) );
        assertEquals( "30", filtered.getParameter( "duration" ) );
    }

    /**
     * The request of the screen as it is: its population fails, which was the internal error
     */
    @Test
    public void testTheUnfilteredRequestFails( )
    {
        MockHttpServletRequest request = newRequest( );
        PrerequisiteDurationConfig config = new PrerequisiteDurationConfig( );

        assertThrows( Exception.class, ( ) -> BeanUtils.populate( config, BeanUtil.convertMap( request.getParameterMap( ) ) ) );
    }

    @Test
    public void testNamesProperty( )
    {
        assertTrue( RequestWithoutProperty.namesProperty( "idPrerequisite", PROPERTY ) );
        assertTrue( RequestWithoutProperty.namesProperty( "IDPREREQUISITE", PROPERTY ) );
        assertTrue( RequestWithoutProperty.namesProperty( "idPrerequisite[0]", PROPERTY ) );
        assertTrue( RequestWithoutProperty.namesProperty( "idPrerequisite(x)", PROPERTY ) );
        assertTrue( RequestWithoutProperty.namesProperty( "idPrerequisite.y", PROPERTY ) );
        assertTrue( RequestWithoutProperty.namesProperty( "id_prerequisite[0]", PROPERTY ) );
        assertTrue( RequestWithoutProperty.namesProperty( "id__prerequisite(x)", PROPERTY ) );
        // a plain alias stays: the screen sets the identifier after the population
        assertFalse( RequestWithoutProperty.namesProperty( "id_prerequisite", PROPERTY ) );
        assertFalse( RequestWithoutProperty.namesProperty( "duration", PROPERTY ) );
        assertFalse( RequestWithoutProperty.namesProperty( "idPrerequisiteType", PROPERTY ) );
    }

    private static MockHttpServletRequest newRequest( )
    {
        MockHttpServletRequest request = new MockHttpServletRequest( );
        request.addParameter( "duration", "30" );
        request.addParameter( "idPrerequisite[0]", "99" );
        request.addParameter( "id_prerequisite(x)", "98" );
        return request;
    }
}
